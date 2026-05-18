package com.oscar.database.server;

import com.oscar.database.domain.Inventory;
import com.oscar.database.domain.InventoryRepository;
import com.oscar.database.exception.ParameterException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private static final String LOCK_PREFIX = "inventory:lock:";
    private static final long LOCK_WAIT_SECONDS = 3;
    private static final long LOCK_LEASE_SECONDS = 10;

    private final InventoryRepository inventoryRepository;
    private final RedissonClient redissonClient;

    @Override
    @Transactional(readOnly = true)
    public Inventory getByProductPid(String productPid) {
        return inventoryRepository.findByProductPid(productPid)
                .orElseThrow(() -> new ParameterException("Inventory not found: " + productPid));
    }

    @Override
    @Transactional
    public Inventory createOrUpdate(String productPid, int quantity) {
        Inventory inventory = inventoryRepository.findByProductPid(productPid)
                .orElseGet(() -> {
                    Inventory i = new Inventory();
                    i.setProductPid(productPid);
                    i.setReservedQuantity(0);
                    return i;
                });
        inventory.setQuantity(quantity);
        return inventoryRepository.save(inventory);
    }

    /**
     * Reserve stock using a distributed Redis lock + optimistic locking.
     * The Redis lock serializes concurrent requests for the same product;
     * @Version provides a final safety net in case of lock expiry under load.
     */
    @Override
    @Transactional
    public boolean reserveStock(String productPid, int quantity) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + productPid);
        try {
            if (!lock.tryLock(LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS)) {
                log.warn("Could not acquire inventory lock for product: {}", productPid);
                return false;
            }
            Inventory inventory = inventoryRepository.findByProductPid(productPid)
                    .orElseThrow(() -> new ParameterException("Inventory not found: " + productPid));

            if (inventory.getAvailableQuantity() < quantity) {
                log.warn("Insufficient stock: product={} available={} requested={}",
                        productPid, inventory.getAvailableQuantity(), quantity);
                return false;
            }
            inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
            inventoryRepository.save(inventory);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional
    public void releaseReservation(String productPid, int quantity) {
        inventoryRepository.findByProductPid(productPid).ifPresent(inventory -> {
            int updated = Math.max(0, inventory.getReservedQuantity() - quantity);
            inventory.setReservedQuantity(updated);
            inventoryRepository.save(inventory);
        });
    }

    @Override
    @Transactional
    public void confirmDeduction(String productPid, int quantity) {
        Inventory inventory = inventoryRepository.findByProductPid(productPid)
                .orElseThrow(() -> new ParameterException("Inventory not found: " + productPid));
        inventory.setQuantity(inventory.getQuantity() - quantity);
        inventory.setReservedQuantity(Math.max(0, inventory.getReservedQuantity() - quantity));
        inventoryRepository.save(inventory);
    }
}

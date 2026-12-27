package com.shop.inventory.application;

import com.shop.inventory.domain.StockItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface StockItemRepository extends JpaRepository<StockItem, Long>, JpaSpecificationExecutor<StockItem> {

    /**
     * Loads the rows and locks them until the transaction ends. If two customers want the last
     * item, the second one waits here and then sees the new number.
     * Always use this method before changing stock.
     * "order by" makes everyone lock in the same order, so two orders cannot block each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StockItem s where s.productId in :productIds order by s.productId")
    List<StockItem> findAndLock(Collection<Long> productIds);

    @Query("select s.productId from StockItem s where s.available > 0")
    List<Long> findProductsInStock();
}

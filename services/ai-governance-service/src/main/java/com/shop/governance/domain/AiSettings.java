package com.shop.governance.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** What the admin decides about the assistant. There is only one row in this table. */
@Entity
@Table(name = "ai_settings")
public class AiSettings {

    public static final Integer ID = 1;

    private static final BigDecimal ONE_MILLION = new BigDecimal(1_000_000);

    @Id
    private Integer id;

    private boolean assistantOn;
    private boolean ordersOn;
    private boolean reviewsOn;
    private boolean buyingOn;

    private long tokensPerCustomer;
    private BigDecimal moneyPerDay;
    private BigDecimal inputPrice;
    private BigDecimal outputPrice;

    @Version
    private Long version;

    protected AiSettings() {
        // JPA needs an empty constructor
    }

    public AiSettings(BigDecimal moneyPerDay, BigDecimal inputPrice, BigDecimal outputPrice) {
        this.id = ID;
        this.assistantOn = true;
        this.moneyPerDay = moneyPerDay;
        this.inputPrice = inputPrice;
        this.outputPrice = outputPrice;
    }

    public void changeSwitches(boolean assistantOn, boolean ordersOn, boolean reviewsOn, boolean buyingOn) {
        this.assistantOn = assistantOn;
        this.ordersOn = ordersOn;
        this.reviewsOn = reviewsOn;
        this.buyingOn = buyingOn;
    }

    public void changeLimits(long tokensPerCustomer, BigDecimal moneyPerDay) {
        this.tokensPerCustomer = tokensPerCustomer;
        this.moneyPerDay = moneyPerDay;
    }

    /** Only for new answers. The cost of old answers stays the same. */
    public void changePrices(BigDecimal inputPrice, BigDecimal outputPrice) {
        this.inputPrice = inputPrice;
        this.outputPrice = outputPrice;
    }

    /** The prices are for 1 million tokens, as in the price lists of the AI companies. */
    public BigDecimal calculateCost(long inputTokens, long outputTokens) {
        BigDecimal input = inputPrice.multiply(BigDecimal.valueOf(inputTokens));
        BigDecimal output = outputPrice.multiply(BigDecimal.valueOf(outputTokens));
        return input.add(output).divide(ONE_MILLION, 6, RoundingMode.HALF_UP);
    }

    /** 100 means that the money for today is used. It can be more, because we know the cost only after an answer. */
    public int getUsedPercent(BigDecimal spentToday) {
        return spentToday.multiply(BigDecimal.valueOf(100)).divide(moneyPerDay, 0, RoundingMode.DOWN).intValue();
    }

    /** Off if the admin says so, or if the money for today is used. */
    public boolean mayAnswer(BigDecimal spentToday) {
        return assistantOn && spentToday.compareTo(moneyPerDay) < 0;
    }

    public boolean isAssistantOn() {
        return assistantOn;
    }

    public boolean isOrdersOn() {
        return ordersOn;
    }

    public boolean isReviewsOn() {
        return reviewsOn;
    }

    public boolean isBuyingOn() {
        return buyingOn;
    }

    public long getTokensPerCustomer() {
        return tokensPerCustomer;
    }

    public BigDecimal getMoneyPerDay() {
        return moneyPerDay;
    }

    public BigDecimal getInputPrice() {
        return inputPrice;
    }

    public BigDecimal getOutputPrice() {
        return outputPrice;
    }

    public Long getVersion() {
        return version;
    }
}

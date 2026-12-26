package com.shop.payment.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

/**
 * A copy of a payment, stored in Elasticsearch and made for searching. MySQL has the real payment.
 *
 * "word_starts" saves the beginnings of each word: for "priya" also "p", "pr", "pri" and "priy". So a part of a word
 * is found, and it is still fast. What the admin types is not cut ("whole_words"). Both are in payment-settings.json.
 *
 * paid and refunded are in 1/10000 of a rupee, because whole numbers have no rounding mistakes.
 * createIndex = false: payment-service must also start when Elasticsearch is down. PaymentIndexService creates it.
 */
@Document(indexName = "payments", createIndex = false)
@Setting(settingPath = "elasticsearch/payment-settings.json")
public record PaymentDocument(
        @Id Long id,
        @Field(type = FieldType.Long) Long orderId,
        @Field(type = FieldType.Text, analyzer = "word_starts", searchAnalyzer = "whole_words") String orderNumber,
        @Field(type = FieldType.Text, analyzer = "word_starts", searchAnalyzer = "whole_words") String allWords,
        @Field(type = FieldType.Text, analyzer = "word_starts", searchAnalyzer = "whole_words") String customerWords,
        @Field(type = FieldType.Keyword) String customerId,
        @Field(type = FieldType.Keyword, index = false) String customerName,  // null if the account was deleted
        @Field(type = FieldType.Keyword, index = false) String customerEmail,
        @Field(type = FieldType.Keyword) String status,
        @Field(type = FieldType.Long) Long paid,
        @Field(type = FieldType.Long) Long refunded) {
}

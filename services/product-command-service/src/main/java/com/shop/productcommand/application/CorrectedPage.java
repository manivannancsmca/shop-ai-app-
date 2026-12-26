package com.shop.productcommand.application;

import org.springframework.data.domain.Page;

/**
 * One page of a search.
 * @param correctedText only if the text had a typing mistake: the words that we searched for instead. Otherwise null
 */
public record CorrectedPage<T>(Page<T> page, String correctedText) {
}

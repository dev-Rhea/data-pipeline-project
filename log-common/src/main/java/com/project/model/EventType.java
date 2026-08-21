package com.project.model;

/**
 * 수집 대상 사용자 행동 이벤트.
 * 퍼널 순서: LOGIN -> VIEW_PAGE -> VIEW_CART -> PURCHASE
 */
public enum EventType {
    LOGIN,
    VIEW_PAGE,
    VIEW_CART,
    PURCHASE
}

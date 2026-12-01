package com.agileflow.backlog.domain;

import com.agileflow.common.error.BusinessRuleException;

/** A work item placed under the wrong type of parent: answered as 400 on the {@code parentId} field. */
public class HierarchyViolationException extends BusinessRuleException {

    public static final String FIELD = "parentId";

    public HierarchyViolationException(String message) {
        super(FIELD, message);
    }
}

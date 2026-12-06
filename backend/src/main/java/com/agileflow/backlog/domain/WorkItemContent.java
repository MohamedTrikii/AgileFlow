package com.agileflow.backlog.domain;

/** The editable text and priority of a backlog item, as given by the user (checked by {@link WorkItem}). */
public record WorkItemContent(String title, String description, Priority priority) {}

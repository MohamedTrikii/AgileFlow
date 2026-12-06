package com.agileflow.team.domain;

/** Role of a user within a specific team (US-04). */
public enum ProjectRole {
    PROJECT_MANAGER("Project Manager", true),
    PRODUCT_OWNER("Product Owner", true),
    TEAM_LEAD("Team Lead", true),
    DEVELOPER("Developer", false);

    private final String label;
    private final boolean uniquePerTeam;

    ProjectRole(String label, boolean uniquePerTeam) {
        this.label = label;
        this.uniquePerTeam = uniquePerTeam;
    }

    public String label() {
        return label;
    }

    /** True for roles where a team may have at most one holder (PM, PO, Team Lead). */
    public boolean isUniquePerTeam() {
        return uniquePerTeam;
    }
}

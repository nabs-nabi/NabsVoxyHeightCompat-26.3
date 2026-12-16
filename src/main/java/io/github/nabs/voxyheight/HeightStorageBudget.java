package io.github.nabs.voxyheight;

public interface HeightStorageBudget {
    int EXPANDED_CACHE_LIMIT = 1024;

    void nabs$useExpandedBudget();
    boolean nabs$usesExpandedBudget();
}


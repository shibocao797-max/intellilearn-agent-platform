package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.LearnerProfile;

/**
 * Data access for learner profiles.
 *
 * Supports lookup by user ID, insertion, full-profile replacement, and existence checks.
 *
 * @author edu-agent
 */
public interface LearnerProfileMapper
{
    /**
     * Find the user's unique profile.
     *
     * @param userId User ID
     * @return Profile entity, or null if none exists
     */
    public LearnerProfile selectProfileByUserId(Long userId);

    /**
     * Insert a new profile (Called when first creating the profile)
     *
     * @param profile Profile entity
     * @return Number of rows inserted
     */
    public int insertProfile(LearnerProfile profile);

    /**
     * Replace the full profile (Called after each profile extraction)
     *
     * @param profile Profile entity (Contains new profileJson / version / dimensionCount)
     * @return Number of updated rows
     */
    public int updateProfile(LearnerProfile profile);

    /**
     * Check whether the user has a profile.
     *
     * @param userId User ID
     * @return true when a profile exists
     */
    public boolean existsByUserId(Long userId);

    /**
     * Load the twenty most recent historical profile versions for the learning timeline.
     */
    public java.util.List<LearnerProfile> selectHistoryByUserId(Long userId);
}

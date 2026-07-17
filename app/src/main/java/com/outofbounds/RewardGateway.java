package com.outofbounds;

interface RewardGateway {
    void requestReward(Runnable onRewardEarned);
}

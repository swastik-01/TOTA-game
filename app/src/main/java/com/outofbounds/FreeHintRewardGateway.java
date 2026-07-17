package com.outofbounds;

final class FreeHintRewardGateway implements RewardGateway {
    @Override
    public void requestReward(Runnable onRewardEarned) {
        onRewardEarned.run();
    }
}

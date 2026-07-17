package com.outofbounds;

final class BuildMode {
    static final boolean DEVELOPER_TOOLS = false;

    private BuildMode() {
    }

    static RewardGateway rewardGateway() {
        return new FreeHintRewardGateway();
    }
}

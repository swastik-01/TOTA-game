package com.outofbounds;

import android.os.Handler;
import android.os.Looper;

final class DebugRewardGateway implements RewardGateway {
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void requestReward(Runnable onRewardEarned) {
        handler.post(onRewardEarned);
    }
}

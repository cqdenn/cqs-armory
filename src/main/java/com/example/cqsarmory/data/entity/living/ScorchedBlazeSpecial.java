package com.example.cqsarmory.data.entity.living;

public abstract class ScorchedBlazeSpecial {
    protected final ScorchedBlaze blaze;

    protected ScorchedBlazeSpecial(ScorchedBlaze blaze) {
        this.blaze = blaze;
    }

    public void tickAttack(int attackTicks) {
    }

    public void onRodDestroyed(ScorchedBlazeRod rod) {
    }

    public void stop() {
    }
}

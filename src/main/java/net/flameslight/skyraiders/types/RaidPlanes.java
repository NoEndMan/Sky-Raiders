package net.flameslight.skyraiders.types;

/**
 * The planes of one raid, set at its first plane wave.
 */
public final class RaidPlanes {
    /** total waves without the bonus wave. */
    public final int totalWaves;
    /** The last wave that got its planes. */
    private int lastWave;

    /**
     * Creates the planes of a raid.
     *
     * @param totalWaves the waves of the raid, without the bonus wave
     */
    public RaidPlanes(int totalWaves) {
        this.totalWaves = totalWaves;
    }

    public int getLastWave() {
        return lastWave;
    }

    public void setLastWave(int lastWave) {
        this.lastWave = lastWave;
    }
}

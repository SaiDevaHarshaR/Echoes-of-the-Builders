package com.ancientbuilders.puzzle;

/** Pure rule for the two-stage west-to-east, then east-to-west rune sequence. */
public final class RuneSequence {
    private RuneSequence() {}

    public static int expectedRune(int stage, int nextIndex) {
        if (stage < 0 || stage > 1) throw new IllegalArgumentException("stage must be 0 or 1");
        if (nextIndex < 0 || nextIndex > 2) throw new IllegalArgumentException("nextIndex must be 0..2");
        return stage == 0 ? nextIndex : 2 - nextIndex;
    }
}

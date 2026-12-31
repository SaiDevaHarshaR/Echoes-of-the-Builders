package com.ancientbuilders.puzzle;

/** Persisted state for one world-generated, multi-stage rune puzzle. */
public record PuzzleProgressRecord(String puzzleKey, int stage, int nextIndex, boolean solved, long updatedTick) {
    public PuzzleProgressRecord {
        if (puzzleKey == null || puzzleKey.isBlank()) throw new IllegalArgumentException("puzzleKey is required");
        stage = Math.max(0, Math.min(2, stage));
        nextIndex = Math.max(0, Math.min(3, nextIndex));
        if (solved) { stage = 2; nextIndex = 3; }
        updatedTick = Math.max(0L, updatedTick);
    }

    public PuzzleProgressRecord withProgress(int newStage, int newIndex, boolean isSolved, long tick) {
        return new PuzzleProgressRecord(puzzleKey, newStage, newIndex, isSolved, tick);
    }
}

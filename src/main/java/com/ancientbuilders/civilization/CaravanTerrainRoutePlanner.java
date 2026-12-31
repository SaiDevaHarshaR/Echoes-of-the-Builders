package com.ancientbuilders.civilization;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Deterministic, bounded A* planner for caravan segments over already-observed safe terrain.
 * The caller is responsible for sampling only naturally loaded columns; this class never has
 * access to a world or chunk API and therefore cannot cause chunk generation/loading.
 */
public final class CaravanTerrainRoutePlanner {
    private static final int[][] NEIGHBOURS = {
            {0, -1}, {1, 0}, {0, 1}, {-1, 0},
            {1, -1}, {1, 1}, {-1, 1}, {-1, -1}
    };
    private static final int ORTHOGONAL_COST = 10;
    private static final int DIAGONAL_COST = 14;
    private static final int HEIGHT_COST = 4;
    private static final int DEFAULT_MAX_EXPANDED = 512;
    private static final int DEFAULT_MAX_STEP = 1;
    private static final int MAX_WAYPOINTS = 289;

    private CaravanTerrainRoutePlanner() {}

    public record Point(int x, int y, int z) {}

    /** A sampled cell is included only when feet/head are clear and the ground is safe. */
    public record Cell(int x, int y, int z, boolean safe, int traversalCost) {
        public Cell {
            traversalCost = Math.max(0, Math.min(40, traversalCost));
        }
        public Cell(int x, int y, int z, boolean safe) {
            this(x, y, z, safe, 4);
        }
    }

    public record Plan(List<Point> waypoints, int cost, int expandedNodes) {
        public Plan {
            waypoints = List.copyOf(waypoints == null ? List.of() : waypoints);
            cost = Math.max(0, cost);
            expandedNodes = Math.max(0, expandedNodes);
        }
    }

    public static Plan plan(Collection<Cell> samples, Point start, Point destination) {
        return plan(samples, start, destination, DEFAULT_MAX_EXPANDED, DEFAULT_MAX_STEP);
    }

    /**
     * Plans a route through the sampled graph. Diagonal movement cannot cut across blocked
     * corners, elevation changes are bounded, and tie-breaking is stable across JVM runs.
     */
    public static Plan plan(Collection<Cell> samples, Point start, Point destination,
                            int maxExpandedNodes, int maxStepHeight) {
        if (samples == null || start == null || destination == null
                || maxExpandedNodes < 1 || maxStepHeight < 0) return null;
        Map<Long, Cell> cells = new HashMap<>();
        for (Cell cell : samples) {
            if (cell == null || !cell.safe()) continue;
            long key = key(cell.x(), cell.z());
            Cell prior = cells.get(key);
            if (prior == null || Math.abs((long) cell.y() - start.y())
                    < Math.abs((long) prior.y() - start.y())) {
                cells.put(key, cell);
            }
        }
        long startKey = key(start.x(), start.z());
        long goalKey = key(destination.x(), destination.z());
        Cell startCell = cells.get(startKey);
        Cell goalCell = cells.get(goalKey);
        if (startCell == null || goalCell == null) return null;
        if (startKey == goalKey) return new Plan(List.of(toPoint(startCell)), 0, 0);

        Comparator<Node> ordering = Comparator.comparingInt(Node::estimatedTotal)
                .thenComparingInt(Node::heuristic)
                .thenComparingInt(Node::cost)
                .thenComparingInt(node -> node.cell().x())
                .thenComparingInt(node -> node.cell().z());
        PriorityQueue<Node> open = new PriorityQueue<>(ordering);
        Map<Long, Integer> bestCost = new HashMap<>();
        Map<Long, Long> parent = new HashMap<>();
        Set<Long> closed = new HashSet<>();
        int initialHeuristic = heuristic(startCell, goalCell);
        open.add(new Node(startKey, startCell, 0, initialHeuristic, initialHeuristic));
        bestCost.put(startKey, 0);
        int expanded = 0;

        while (!open.isEmpty() && expanded < maxExpandedNodes) {
            Node current = open.poll();
            Integer known = bestCost.get(current.key());
            if (known == null || current.cost() != known || !closed.add(current.key())) continue;
            expanded++;
            if (current.key() == goalKey) {
                List<Point> route = reconstruct(current.key(), startKey, parent, cells);
                return new Plan(boundRoute(route, MAX_WAYPOINTS), current.cost(), expanded);
            }

            for (int[] direction : NEIGHBOURS) {
                int nextX = current.cell().x() + direction[0];
                int nextZ = current.cell().z() + direction[1];
                long nextKey = key(nextX, nextZ);
                if (closed.contains(nextKey)) continue;
                Cell next = cells.get(nextKey);
                if (next == null) continue;
                int elevation = Math.abs(next.y() - current.cell().y());
                if (elevation > maxStepHeight) continue;
                boolean diagonal = direction[0] != 0 && direction[1] != 0;
                if (diagonal && (!cells.containsKey(key(current.cell().x() + direction[0], current.cell().z()))
                        || !cells.containsKey(key(current.cell().x(), current.cell().z() + direction[1])))) {
                    continue;
                }
                int stepCost = (diagonal ? DIAGONAL_COST : ORTHOGONAL_COST)
                        + elevation * HEIGHT_COST + next.traversalCost();
                int candidateCost = current.cost() > Integer.MAX_VALUE - stepCost
                        ? Integer.MAX_VALUE : current.cost() + stepCost;
                Integer previous = bestCost.get(nextKey);
                if (previous != null && candidateCost >= previous) continue;
                bestCost.put(nextKey, candidateCost);
                parent.put(nextKey, current.key());
                int h = heuristic(next, goalCell);
                int f = candidateCost > Integer.MAX_VALUE - h ? Integer.MAX_VALUE : candidateCost + h;
                open.add(new Node(nextKey, next, candidateCost, h, f));
            }
        }
        return null;
    }

    private static List<Point> reconstruct(long goal, long start, Map<Long, Long> parent,
                                           Map<Long, Cell> cells) {
        List<Point> reversed = new ArrayList<>();
        long current = goal;
        reversed.add(toPoint(cells.get(current)));
        while (current != start && reversed.size() <= cells.size()) {
            Long previous = parent.get(current);
            if (previous == null) return List.of();
            current = previous;
            Cell cell = cells.get(current);
            if (cell == null) return List.of();
            reversed.add(toPoint(cell));
        }
        if (current != start) return List.of();
        Collections.reverse(reversed);
        return reversed;
    }

    /** Keeps every adjacent step so the physical actor never jumps across an unvisited cell. */
    private static List<Point> boundRoute(List<Point> points, int maxWaypoints) {
        if (points == null || points.isEmpty() || points.size() > maxWaypoints) return List.of();
        return List.copyOf(points);
    }

    private static int heuristic(Cell from, Cell to) {
        int dx = Math.abs(from.x() - to.x());
        int dz = Math.abs(from.z() - to.z());
        int diagonal = Math.min(dx, dz);
        int straight = Math.max(dx, dz) - diagonal;
        long value = (long) diagonal * DIAGONAL_COST + (long) straight * ORTHOGONAL_COST
                + (long) Math.abs(from.y() - to.y()) * HEIGHT_COST;
        return (int) Math.min(Integer.MAX_VALUE, value);
    }

    private static Point toPoint(Cell cell) { return new Point(cell.x(), cell.y(), cell.z()); }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffff_ffffL);
    }

    private record Node(long key, Cell cell, int cost, int heuristic, int estimatedTotal) {}
}

package ViperX;

import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.Direction;
import battlecode.common.GameActionException;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class Exploration {
    private static boolean[][] visited; // Tracks visited locations
    private static int[][] lastVisited; // Tracks the last turn each location was visited
    private static int mapWidth;
    private static int mapHeight;
    private static MapLocation center;
    private static final double ALPHA = 0.7; // Weight for distance to current position
    private static final double BETA_BASE = 0.2; // Base weight for distance to center
    private static final double GAMMA_BASE = 0.5; // Base weight for recency of visits
    private static final double CORNER_WEIGHT = 0.3; // Additional weight for unexplored corners
    private static Queue<MapLocation> frontierQueue; // Queue for storing frontiers
    static Random rng;

    public static void start(RobotController rc) {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        visited = new boolean[mapWidth][mapHeight];
        lastVisited = new int[mapWidth][mapHeight];
        frontierQueue = new Queue<>(mapWidth * mapHeight); // Initialize the queue with max capacity
        rng = new Random(rc.getID());
        center = new MapLocation(mapWidth >> 1, mapHeight >> 1);
    }

    // Mark the current location as visited
    public static void updateVisited(RobotController rc) {
        MapLocation current = rc.getLocation();
        visited[current.x][current.y] = true;
        lastVisited[current.x][current.y] = rc.getRoundNum(); // Update last visited round
    }

    // Find the nearest unexplored frontier
    public static MapLocation findNearestFrontier(RobotController rc) throws GameActionException {
        MapLocation current = rc.getLocation();
        frontierQueue.clear(); // Reset the frontier queue before starting BFS

        frontierQueue.enqueue(current); // Start from the current location
        Set<MapLocation> visitedQueue = new HashSet<>();
        visitedQueue.add(current);

        while (!frontierQueue.isEmpty()) {
            MapLocation loc = frontierQueue.dequeue();

            if (isFrontier(loc)) {
                return loc;
            }

            // Explore adjacent locations
            DynamicArray<MapLocation> neighbors = new DynamicArray<>();
            for (Direction dir : Direction.values()) {
                MapLocation next = loc.add(dir);

                if (isValidLocation(next) && !visitedQueue.contains(next)) {
                    // Check if the target can be sensed, is not a ruin or wall, and is not off the map
                    if (rc.canSenseLocation(next) && rc.senseMapInfo(next).isPassable() && !rc.isLocationOccupied(next)) {
                        neighbors.add(next);
                    }
                }
            }

            // Sort neighbors by priority (closer locations and less recently visited first)
            neighbors.sort((a, b) -> {
                try {
                    return Double.compare(
                            calculatePriority(rc, a), calculatePriority(rc, b));
                } catch (GameActionException e) {
                    throw new RuntimeException(e);
                }
            });

            // Shuffle the list to add some randomness in the direction exploration order
            shuffle(rc, neighbors);

            // Add the sorted and shuffled neighbors to the frontier queue
            for (int i = 0; i < neighbors.getSize(); i++) {
                MapLocation next = neighbors.get(i);
                frontierQueue.enqueue(next);
                visitedQueue.add(next);
            }
        }
        return null; // No frontier found
    }

    // Check if the location is a frontier (next to unexplored terrain)
    public static boolean isFrontier(MapLocation loc) {
        if (!isValidLocation(loc) || visited[loc.x][loc.y]) {
            return false;
        }
        for (Direction dir : Direction.values()) {
            MapLocation adjacent = loc.add(dir);
            if (isValidLocation(adjacent) && !visited[adjacent.x][adjacent.y]) {
                return true;
            }
        }
        return false;
    }

    // Move towards the specified location
    public static void moveToLocation(RobotController rc, MapLocation target) throws GameActionException {
        if (rc.canMove(rc.getLocation().directionTo(target))) {
            rc.move(rc.getLocation().directionTo(target));
        }
    }

    // Check if the location is within map bounds
    public static boolean isValidLocation(MapLocation loc) {
        return loc.x >= 0 && loc.x < mapWidth && loc.y >= 0 && loc.y < mapHeight;
    }

    private static void shuffle(RobotController rc, DynamicArray<MapLocation> array) {
        // Simple shuffle using Fisher-Yates algorithm
        for (int i = array.getSize() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            MapLocation temp = array.get(i);
            array.set(i, array.get(j));
            array.set(j, temp);
        }
    }

    private static double calculatePriority(RobotController rc, MapLocation loc) throws GameActionException {
        double distanceToCurrent = rc.getLocation().distanceSquaredTo(loc);
        double distanceToCenter = center.distanceSquaredTo(loc) * 2000.0 / rc.getRoundNum();

        // Dynamic scaling of GAMMA and BETA
        double dynamicGamma = calculateDynamicGamma(rc, loc);
        double dynamicBeta = calculateDynamicBeta(rc, loc);

        // Corner and edge prioritization
        double cornerBonus = calculateCornerBonus(loc);

        // Recency calculation
        int currentRound = rc.getRoundNum();
        int lastVisitedRound = lastVisited[loc.x][loc.y];
        double recency = currentRound - lastVisitedRound;

        // Combine distances with weights, recency, and corner bonus
        return ALPHA * distanceToCurrent + dynamicBeta * distanceToCenter - dynamicGamma * recency - cornerBonus;
    }

    private static double calculateDynamicGamma(RobotController rc, MapLocation loc) {
        double distanceToCenter = center.distanceSquaredTo(rc.getLocation());
        double maxDistance = Math.max(mapWidth, mapHeight) * Math.max(mapWidth, mapHeight);

        // Increase GAMMA as the robot gets closer to the center
        return GAMMA_BASE * (1 - distanceToCenter / maxDistance);
    }

    private static double calculateDynamicBeta(RobotController rc, MapLocation loc) {
        double distanceToCenter = center.distanceSquaredTo(loc);
        double maxDistance = Math.max(mapWidth, mapHeight) * Math.max(mapWidth, mapHeight);

        // Increase BETA as the robot moves further from the center
        return BETA_BASE * (distanceToCenter / maxDistance);
    }

    private static double calculateCornerBonus(MapLocation loc) {
        int dx = Math.min(loc.x, mapWidth - 1 - loc.x); // Distance to nearest vertical edge
        int dy = Math.min(loc.y, mapHeight - 1 - loc.y); // Distance to nearest horizontal edge

        return CORNER_WEIGHT / Math.max(1, dx + dy); // High weight for corners
    }
}

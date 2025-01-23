package ViperX;

import battlecode.common.*;

import java.util.Random;

public class Exploration {
    private static boolean[][] visited; // Tracks visited locations
    private static int[][] lastVisited; // Tracks the last turn each location was visited
    private static int mapWidth;
    private static int mapHeight;
    private static MapLocation center;
    private static Queue<MapLocation> frontierQueue; // Queue for storing frontiers
    private static Random rng;

    private static Direction currentDirection = Direction.NORTH; // Start facing North
    private static MapLocation lastLocation = null; // Track the last location visited
    private static int stuckCounter = 0; // Counter to detect if the robot is stuck

    public static void start(RobotController rc) {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        visited = new boolean[mapWidth][mapHeight];
        lastVisited = new int[mapWidth][mapHeight];
        frontierQueue = new Queue<>(mapWidth * mapHeight); // Initialize the queue with max capacity
        rng = new Random(rc.getID());
        center = new MapLocation(mapWidth >> 1, mapHeight >> 1);
        currentDirection = Direction.values()[rng.nextInt(8)]; // Randomize initial direction
    }

    // Mark the current location as visited
    public static void updateVisited(RobotController rc) {
        MapLocation current = rc.getLocation();
        visited[current.x][current.y] = true;
        lastVisited[current.x][current.y] = rc.getRoundNum(); // Update last visited round
        lastLocation = current; // Save last visited location
    }

    public static void moveInHamiltonianCycle(RobotController rc) throws GameActionException {
        MapLocation current = rc.getLocation();

        // Check if stuck (no movement in recent turns)
        if (isStuck(rc)) {
            // If stuck, prioritize opposite direction
            currentDirection = currentDirection.opposite();

            // Try moving in the opposite direction
            MapLocation oppositeLocation = current.add(currentDirection);
            if (isValidLocation(oppositeLocation) && rc.canMove(currentDirection) && !isPainted(rc, oppositeLocation)) {
                rc.move(currentDirection);
                updateVisited(rc);
                stuckCounter = 0; // Reset stuck counter
                return;
            }

            // If still stuck, explore all directions
            for (Direction dir : Direction.allDirections()) {
                MapLocation potentialLocation = current.add(dir);
                if (isValidLocation(potentialLocation) && rc.canMove(dir) && !visited[potentialLocation.x][potentialLocation.y] && !isPainted(rc, potentialLocation)) {
                    currentDirection = dir; // Update direction
                    rc.move(dir);
                    updateVisited(rc);
                    stuckCounter = 0; // Reset stuck counter
                    return;
                }
            }

            // If no valid move, increment stuck counter and return
            stuckCounter++;
            return;
        }

        // Move in the current direction
        MapLocation nextLocation = current.add(currentDirection);

        // If the next location is invalid, painted, or occupied, switch direction
        if (!isValidLocation(nextLocation) || isPainted(rc, nextLocation) || rc.isLocationOccupied(nextLocation) || !rc.canMove(currentDirection)) {
            currentDirection = findNextValidDirection(rc, current); // Find a valid direction
            nextLocation = current.add(currentDirection);
        }

        // Move to the next location if valid
        if (isValidLocation(nextLocation) && rc.canMove(currentDirection)) {
            rc.move(currentDirection); // Move in the valid direction
            updateVisited(rc);
            stuckCounter = 0; // Reset stuck counter if the robot has moved
        } else {
            stuckCounter++; // Increment stuck counter if no movement was made
        }
    }

    // Check if the location is valid (within map bounds)
    public static boolean isValidLocation(MapLocation loc) {
        return loc.x >= 0 && loc.x < mapWidth && loc.y >= 0 && loc.y < mapHeight;
    }

    // Check if a location is painted
    private static boolean isPainted(RobotController rc, MapLocation loc) throws GameActionException {
        return rc.canSenseLocation(loc) && rc.senseMapInfo(loc).getPaint() != PaintType.EMPTY;
    }

    // Randomize direction when stuck
    private static void randomizeDirection() {
        currentDirection = Direction.values()[rng.nextInt(Direction.values().length)];
    }

    // Detect if the robot is stuck (no movement in recent turns)
    private static boolean isStuck(RobotController rc) {
        return lastLocation != null && rc.getLocation().equals(lastLocation) && stuckCounter >= 3;
    }

    // Find the next valid direction to move (randomized order)
    private static Direction findNextValidDirection(RobotController rc, MapLocation current) throws GameActionException {
        Direction[] directions = Direction.values(); // All possible directions
        shuffleArray(directions); // Shuffle the directions

        for (Direction direction : directions) {
            if (rc.canMove(direction)) {
                return direction;
            }
        }

        return currentDirection; // Default to current direction if no valid moves found
    }

    // Shuffle an array of directions
    private static void shuffleArray(Direction[] array) {
        for (int i = array.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Direction temp = array[i];
            array[i] = array[j];
            array[j] = temp;
        }
    }
}

package LastSubmission2;

import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.PaintType;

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
    private static final double PAINTED_PENALTY = 1000.0; // High penalty for painted areas
    private static Queue<MapLocation> frontierQueue; // Queue for storing frontiers
    static Random rng;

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
        currentDirection = Direction.values()[rng.nextInt(8)];
    }

    // Mark the current location as visited
    public static void updateVisited(RobotController rc) {
        MapLocation current = rc.getLocation();
        visited[current.x][current.y] = true;
        lastVisited[current.x][current.y] = rc.getRoundNum(); // Update last visited round
        lastLocation = current; // Save last visited location
    }

    // Move in a Hamiltonian cycle-like manner
    public static void moveInHamiltonianCycle(RobotController rc) throws GameActionException {
        MapLocation current = rc.getLocation();

        // Check if stuck (no movement in recent turns)
        if (isStuck()) {
            // Randomize direction to break out of stuck condition
            randomizeDirection();
            stuckCounter = 0; // Reset stuck counter after changing direction
        }

        // Check for boundary condition to prevent getting stuck
        if (isAtBoundary(rc)) {
            // If the robot is stuck near a boundary, switch direction
            currentDirection = currentDirection.opposite();
        }

        // Move in the current direction
        MapLocation nextLocation = current.add(currentDirection);

        // If the next location is invalid, painted, or occupied, switch direction
        if (!isValidLocation(nextLocation) || isPainted(rc, nextLocation) || rc.isLocationOccupied(nextLocation) || !rc.canMove(currentDirection)) {
            // Try rotating to a new direction
            currentDirection = currentDirection.rotateRight();
            nextLocation = current.add(currentDirection);

            // Initialize a counter to track loop iterations
            int counter = 0;

            // Run the loop until a valid location is found or the counter reaches 8
            while ((!isValidLocation(nextLocation) || isPainted(rc, nextLocation) || rc.isLocationOccupied(nextLocation) || !rc.canMove(currentDirection)) && counter < 8) {
                currentDirection = currentDirection.rotateLeft().rotateLeft();
                nextLocation = current.add(currentDirection);
                counter++;
            }

            // If the counter reaches 8, return (exit the function or take action)
            if (counter == 8) {
                for (Direction dir : Direction.allDirections()) {
                    if (rc.canMove(dir)) {
                        rc.move(dir);
                    }
                }
                return;  // Or take any other action if needed
            }


        }

        // Ensure we haven't visited this location yet
        if (visited[nextLocation.x][nextLocation.y]) {
            // If we've visited the location, reverse direction
            currentDirection = currentDirection.opposite();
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

    // Check if the robot is at a boundary or corner
    private static boolean isAtBoundary(RobotController rc) {
        MapLocation current = rc.getLocation();
        return current.x <= 1 || current.x >= mapWidth - 2 || current.y <= 1 || current.y >= mapHeight - 2;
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
    private static boolean isStuck() {
        return stuckCounter >= 5; // If the robot hasn't moved for 5 turns, it's considered stuck
    }

    // Revisit locations if they decay in value over time (based on priority)
    private static double calculatePriority(RobotController rc, MapLocation loc) throws GameActionException {
        if (isPainted(rc, loc)) {
            return PAINTED_PENALTY;
        }

        double distanceToCurrent = rc.getLocation().distanceSquaredTo(loc);
        double distanceToCenter = center.distanceSquaredTo(loc) * 2000.0 / rc.getRoundNum();

        // Dynamic scaling of GAMMA and BETA
        double dynamicGamma = calculateDynamicGamma(rc, loc);
        double dynamicBeta = calculateDynamicBeta(rc, loc);

        // Corner and edge prioritization
        double cornerBonus = calculateCornerBonus(loc) - rc.getRoundNum() / 200.0;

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

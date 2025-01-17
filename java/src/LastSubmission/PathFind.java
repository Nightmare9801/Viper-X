package LastSubmission;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

public class PathFind {

    static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };

    /**
     * Bug navigation logic to reach a target while avoiding obstacles.
     * @param start Starting location.
     * @param target Target location.
     * @return Direction to move towards the target.
     */
    static Direction bugNavigate(MapLocation start, MapLocation target, RobotController rc) throws GameActionException {
        // Calculate the direction to the target
        Direction dirToTarget = start.directionTo(target);

        // If we can move directly to the target, do so
        if (rc.canMove(dirToTarget)) {
            return dirToTarget;
        }

        // Handle obstacles using Bug 2 logic
        MapLocation currentLocation = rc.getLocation();
        int distanceToTarget = currentLocation.distanceSquaredTo(target);

        // Circumnavigate the obstacle
        Direction bestDirection = null;
        double minDistance = Integer.MAX_VALUE;

        // Iterate over all possible directions
        for (Direction dir : directions) {
            MapLocation neighbor = currentLocation.add(dir);

            // Check if the move is valid
            if (rc.canMove(dir) && rc.onTheMap(neighbor)) {
                double distToTarget = Math.sqrt(neighbor.distanceSquaredTo(target));

                // Prefer moves closer to the target and along the m-line
                if (distToTarget < minDistance || (distToTarget == minDistance && dir == dirToTarget)) {
                    bestDirection = dir;
                    minDistance = distToTarget;
                }
            }
        }

        // Return the best direction found or null if no valid move exists
        return bestDirection;
    }

}

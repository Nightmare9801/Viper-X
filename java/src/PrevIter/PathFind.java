package PrevIter;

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
        Direction dirToTarget = start.directionTo(target);

        if (rc.canMove(dirToTarget)) {
            // If directly movable towards target, move in that direction
            return dirToTarget;
        }

        // Bug mode: Circumnavigate obstacles
        for (Direction dir : directions) {
            MapLocation neighbor = start.add(dir);
            if (rc.canMove(dir) && rc.onTheMap(neighbor)) {
                return dir; // Move along the obstacle boundary
            }
        }

        // No valid move found, return null
        return null;
    }
}

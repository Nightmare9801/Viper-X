package LastSubmission;

import battlecode.common.Direction;
import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;

import java.util.HashSet;

public class PathFind {

    static MapLocation prevDest = null;
    static HashSet<MapLocation> line = null;
    static int obstacleStartDist = 0;
    static boolean isTracing = false;
    static Direction tracingDir= null;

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


    public static void bug2(RobotController rc, MapLocation target) throws GameActionException{

        if(!target.equals(prevDest)) {
            prevDest = target;
            line = createLine(rc.getLocation(), target);
        }

        for(MapLocation loc : line) {
            rc.setIndicatorDot(loc, 255, 0, 0);
        }

        if(!isTracing) {
            Direction dir = rc.getLocation().directionTo(target);
            rc.setIndicatorDot(rc.getLocation().add(dir), 255, 0, 0);

            if(rc.canMove(dir)){
                rc.move(dir);
            } else {
                isTracing = true;
                obstacleStartDist = rc.getLocation().distanceSquaredTo(target);
                tracingDir = dir;
            }
        } else {
            if(line.contains(rc.getLocation()) && rc.getLocation().distanceSquaredTo(target) < obstacleStartDist) {
                isTracing = false;
            }

            for(int i = 0; i < 9; i++){
                if(rc.canMove(tracingDir)){
                    rc.move(tracingDir);
                    tracingDir = tracingDir.rotateRight();
                    tracingDir = tracingDir.rotateRight();
                    break;
                } else {
                    tracingDir = tracingDir.rotateLeft();
                }
            }
        }
    }

    // Bresenham's line algorithm for bug2
    public static HashSet<MapLocation> createLine(MapLocation a, MapLocation b) {
        HashSet<MapLocation> locs = new HashSet<>();
        int x = a.x, y = a.y;
        int dx = b.x - a.x;
        int dy = b.y - a.y;
        int sx = (int) Math.signum(dx);
        int sy = (int) Math.signum(dy);
        dx = Math.abs(dx);
        dy = Math.abs(dy);
        int d = Math.max(dx,dy);
        int r = d/2;
        if (dx > dy) {
            for (int i = 0; i < d; i++) {
                locs.add(new MapLocation(x, y));
                x += sx;
                r += dy;
                if (r >= dx) {
                    locs.add(new MapLocation(x, y));
                    y += sy;
                    r -= dx;
                }
            }
        }
        else {
            for (int i = 0; i < d; i++) {
                locs.add(new MapLocation(x, y));
                y += sy;
                r += dx;
                if (r >= dy) {
                    locs.add(new MapLocation(x, y));
                    x += sx;
                    r -= dy;
                }
            }
        }
        locs.add(new MapLocation(x, y));
        return locs;
    }
}

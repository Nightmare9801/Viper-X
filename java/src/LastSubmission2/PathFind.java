package LastSubmission2;

import battlecode.common.*;

import java.util.HashSet;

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

    static MapLocation prevDest = null;
    static HashSet<MapLocation> line = null;
    static int obstacleStartDist = 0;
    static boolean isTracing = false;
    static Direction tracingDir= null;
    final static int MAX_NEGATIVE_TILES = 15;

    /**
     * Bug navigation logic to reach a target while avoiding obstacles.
     * @param start Starting location.
     * @param target Target location.
     * @return Direction to move towards the target.
     */
    static Direction bugNavigate(MapLocation start, MapLocation target, RobotController rc) throws GameActionException {
        MapLocation currentLocation = rc.getLocation();
        Direction dirToTarget = start.directionTo(target);

        // If we can move directly to the target and avoid penalties, do so
        if (rc.canMove(dirToTarget) && !isNearAllies(currentLocation.add(dirToTarget), rc)) {
            return dirToTarget;
        }

        // Bellman-Ford relaxation logic
        Direction bestDirection = null;
        double bestCost = Double.MAX_VALUE; // Tracks the "cost" to move in a direction

        for (Direction dir : directions) {
            MapLocation neighbor = currentLocation.add(dir);

            // Only consider locations that are within sensing range
            if (!rc.canSenseLocation(neighbor)) {
                continue;
            }

            // Check if the move is valid
            if (rc.canMove(dir) && rc.onTheMap(neighbor)) {
                // Calculate the "cost" for this move
                double distToTarget = Math.sqrt(neighbor.distanceSquaredTo(target));
                double penalty = isNearAllies(neighbor, rc) ? 10.0 : 0.0; // High penalty for being near allies
                double cost = distToTarget + penalty;

                // Update best direction if this move is better
                if ((cost < bestCost) || (cost == bestCost && dir == dirToTarget)) {
                    bestCost = cost;
                    bestDirection = dir;
                }
            }
        }

        // If no non-penalized path is found, take the best path even if it has a penalty

        // Return the best non-penalized direction or null if no valid move exists
        return bestDirection;
    }

    // Utility function to determine if a location is near allies
    static boolean isNearAllies(MapLocation loc, RobotController rc) throws GameActionException {
        RobotInfo[] nearbyAllies = rc.senseNearbyRobots(loc, 2, rc.getTeam());
        return nearbyAllies.length > 0;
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

    public static boolean bug2WithFailure(RobotController rc, MapLocation target) throws GameActionException{

        int negativeTileCount = 0;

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
                    negativeTileCount++;
                    tracingDir = tracingDir.rotateRight();
                    tracingDir = tracingDir.rotateRight();
                    break;
                } else {
                    tracingDir = tracingDir.rotateLeft();
                }
                if (rc.getPaint() < 50) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean bug2WithFailureWithRuins(RobotController rc, MapLocation target) throws GameActionException{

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
                    if (isEnemyTowersNearby(rc)) {
                        return true;
                    }
                    tracingDir = tracingDir.rotateRight();
                    tracingDir = tracingDir.rotateRight();
                    break;
                } else {
                    tracingDir = tracingDir.rotateLeft();
                }

                if (rc.getPaint() < 50) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean isEnemyTowersNearby(RobotController rc) throws GameActionException {
        for (MapLocation loc : rc.senseNearbyRuins(8)) {
            if(rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                return true;
            }
        }
        return false;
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

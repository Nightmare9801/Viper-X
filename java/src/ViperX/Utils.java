package ViperX;

import battlecode.common.*;

public class Utils {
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

    public static int getDirectionIndex(Direction dir) {
        if (dir == Direction.CENTER) return -1;
        return (dir.ordinal() - Direction.NORTH.ordinal() + 8) % 8;
    }

    public static Direction getOppositeDirection(Direction dir) {
        int index = getDirectionIndex(dir);
        int oppositeIndex = (index + 4) % directions.length;
        return directions[oppositeIndex];
    }

    public static MapLocation getHorizontalSymmetricalLocation(MapLocation loc, int[][] map) {
        int u = map.length - 1;
        int k = map[0].length - 1;

        return new MapLocation(loc.x, k - loc.y);
    }

    public static MapLocation getVerticalSymmetricalLocation(MapLocation loc, int[][] map) {
        int u = map.length - 1;
        int k = map[0].length - 1;

        return new MapLocation(u - loc.x, loc.y);
    }

    public static MapLocation getRotationalSymmetricalLocation(MapLocation loc, int[][] map) {
        int u = map.length - 1;
        int k = map[0].length - 1;

        return new MapLocation(u - loc.x, k - loc.y);
    }

    static void withdrawPaint(RobotController rc, int amount) throws GameActionException {
        for(MapInfo info : rc.senseNearbyMapInfos()) {
            MapLocation loc = info.getMapLocation();
            if(info.hasRuin() && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                rc.transferPaint(loc, Math.max(-rc.senseRobotAtLocation(loc).getPaintAmount(), -amount));
            }
        }
    }
}

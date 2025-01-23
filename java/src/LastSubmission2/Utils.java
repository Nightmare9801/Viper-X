package LastSubmission2;

import battlecode.common.*;

import static ViperX.PathFind.bug2;

public class Utils {

    static public MapLocation[] detectedTowers = new MapLocation[144];
    static int head = 0;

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

    static void withdrawPaintMicro(RobotController rc, int amount) throws GameActionException {
        if(detectedTowers[0] == null) {
            return;
        }
        Object[] result = getNearestTower(rc);
        MapLocation nearestTower = (MapLocation) result[0];
        rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Started Going");
        while(!rc.canSenseLocation(nearestTower)) {
            bug2(rc, nearestTower);
        }
        while(rc.canSenseLocation(nearestTower) && !rc.canTransferPaint(nearestTower, Math.max(-rc.senseRobotAtLocation(nearestTower).getPaintAmount(), -amount))) {
            bug2(rc, nearestTower);
        }
        rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Finished Going");
        if(rc.canSenseLocation(nearestTower) && (rc.senseRobotAtLocation(nearestTower) != null && rc.senseRobotAtLocation(nearestTower).getTeam().equals(rc.getTeam()))) {
            rc.transferPaint(nearestTower, Math.max(-rc.senseRobotAtLocation(nearestTower).getPaintAmount(), -amount));
            rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Transferred");
        } else if(rc.canSenseLocation(nearestTower) && rc.senseRobotAtLocation(nearestTower) == null) {
            int o = (int) result[1];
            System.arraycopy(detectedTowers, o + 1, detectedTowers, o, 143 - o);
            withdrawPaintMicro(rc, amount);
        }
    }

    private static Object[] getNearestTower(RobotController rc) {
        MapLocation returner = detectedTowers[0];
        int dist = Integer.MAX_VALUE;
        int k = 0;
        for(int i = 1; i < head; i++) {
            int currDist = returner.distanceSquaredTo(detectedTowers[i]);
            if(currDist < dist) {
                returner = detectedTowers[i];
                dist = currDist;
                k = i;
            }
        }
        return new Object[]{returner, k};
    }

    static void senseTowers(RobotController rc) throws GameActionException {
        for(MapLocation loc : rc.senseNearbyRuins(-1)) {
            if(rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam()) && (rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_ONE_PAINT_TOWER || rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_TWO_PAINT_TOWER || rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_THREE_PAINT_TOWER)) {
                boolean isOk = true;
                for(int i = 0; i < head; i++) {
                    if(detectedTowers[i].equals(loc)){
                        isOk = false;
                        break;
                    }
                }
                if(isOk) {
                    detectedTowers[head] = loc;
                    head++;
                }
            } else {
                int o = -1;
                for(int i = 0; i < head; i++) {
                    if(detectedTowers[i].equals(loc)){
                        o = i;
                        break;
                    }
                }
                if(o > -1) {
                    System.arraycopy(detectedTowers, o + 1, detectedTowers, o, 143 - o);
                    head--;
                }
            }
        }
    }
}

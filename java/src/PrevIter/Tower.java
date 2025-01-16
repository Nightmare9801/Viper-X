package PrevIter;

import battlecode.common.*;

import java.util.Random;

public class Tower {

    static int numSoldier = 0;
    static int numMopper = 0;
    static int numSplasher = 0;

    static int[][] map = null;

    static final Random rng = new Random(6147);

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
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException {

        if(map == null) {
            map = new int[rc.getMapWidth() + 1][rc.getMapHeight() + 1];
        }

        // Pick a direction to build in.
        Direction dir = directions[rng.nextInt(directions.length)];
        MapLocation nextLoc = rc.getLocation().add(dir);

        /*for (Direction d : directions) {
            if(rc.senseRobotAtLocation(rc.getLocation().add(d)) == null) {
                nextLoc = rc.getLocation().add(d);
                break;
            }
        }*/

        int totalUnits = numSoldier + numMopper + numSplasher;

        MapLocation[] identifiedLoc = new MapLocation[3];
        identifiedLoc[0] = Utils.getHorizontalSymmetricalLocation(rc.getLocation(), map);
        identifiedLoc[1] = Utils.getRotationalSymmetricalLocation(rc.getLocation(), map);
        identifiedLoc[2] = Utils.getVerticalSymmetricalLocation(rc.getLocation(), map);

        int[] encoded = new int[3];
        encoded[0] = (identifiedLoc[0].x << 26) | (identifiedLoc[0].y << 20) | 0b100;
        encoded[1] = (identifiedLoc[1].x << 26) | (identifiedLoc[1].y << 20) | 0b100;
        encoded[2] = (identifiedLoc[2].x << 26) | (identifiedLoc[2].y << 20) | 0b100;

        if(rc.canUpgradeTower(rc.getLocation()) && totalUnits % 10 == 0 && totalUnits != 0) {
            rc.upgradeTower(rc.getLocation());
            System.out.println("Upgraded !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!" + rc.getID());
        } else {// Determine the next unit type based on the ratio
            if (totalUnits % 6 < 3) { // 3 out of 6 should be Soldiers
                for (int j = 0; j < 10; j++) {
                    /*if( (rc.senseRobotAtLocation(nextLoc)) != null) {
                        for (Direction d : directions) {
                            if(rc.senseRobotAtLocation(rc.getLocation().add(d)) == null) {
                                nextLoc = rc.getLocation().add(d);
                                break;
                            }
                        }
                    }*/
                    if (rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
                        rc.buildRobot(UnitType.SOLDIER, nextLoc);
                        double r = Math.random();
                        if (r < 0.5) {
                            for (int i : encoded) {
                                if (rc.canSendMessage(nextLoc, i)) {
                                    rc.sendMessage(nextLoc, i);
                                }
                            }
                        }
                        numSoldier++;
                    }
                }
            } else if (totalUnits % 6 < 5) { // 2 out of 6 should be Splashers
                if (rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                    rc.buildRobot(UnitType.SPLASHER, nextLoc);
                    //System.out.println("BUILT A SPLASHER");
                    for (int i : encoded) {
                        if (rc.canSendMessage(nextLoc, i)) {
                            rc.sendMessage(nextLoc, i);
                        }
                    }
                    numSplasher++;
                }
            } else { // 1 out of 7 should be Moppers
                if (rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                    rc.buildRobot(UnitType.MOPPER, nextLoc);
                    //System.out.println("BUILT A MOPPER");
                    numMopper++;
                }
            }
        }

        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            int msg = m.getBytes();
            if((msg & 1) == 1){
                RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo ally : allyRobots) {
                    if (rc.canSendMessage(ally.location, msg)) {
                        rc.sendMessage(ally.location, msg);
                    }
                }
            } else if ((msg & 0b10) == 0b10)  {

                MapLocation loc = new MapLocation((msg >> 26) & 0b111111, (msg >> 20) & 0b111111);
                if (rc.onTheMap(loc) && rc.canTransferPaint(loc, rc.getPaint() >> 1)) {
                    rc.transferPaint(loc, rc.getPaint() >> 1);
                    System.out.println("Successfully transferred paint.");
                }
            }
        }

        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if(enemyRobots.length != 0) {
            for(int i = 0; i < enemyRobots.length; i++){
                MapLocation loc = enemyRobots[i].getLocation();
                if (rc.canAttack(loc)) {
                    rc.attack(loc);
                    break;
                }
            }
        }
    }
}

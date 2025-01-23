package LastSubmission2;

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

        switch (rc.getType()) {
            case UnitType.LEVEL_ONE_DEFENSE_TOWER, UnitType.LEVEL_TWO_DEFENSE_TOWER -> {
                runDefenseTower(rc);
                return;
            }
            case UnitType.LEVEL_THREE_DEFENSE_TOWER -> {
                runDefenseTowerLvl3(rc);
                return;
            }
            case UnitType.LEVEL_ONE_MONEY_TOWER, UnitType.LEVEL_TWO_MONEY_TOWER -> {
                runMoneyTower(rc);
                return;
            }
            case UnitType.LEVEL_THREE_MONEY_TOWER -> {
                runMoneyTowerLvl3(rc);
                return;
            }
        }

        MapLocation nextLoc = getNextBuildLocation(rc);

        /*for (Direction d : directions) {
            if(rc.senseRobotAtLocation(rc.getLocation().add(d)) == null) {
                nextLoc = rc.getLocation().add(d);
                break;
            }
        }*/

        if(rc.getID() > 1000 && rc.getType() != UnitType.LEVEL_THREE_PAINT_TOWER && rc.getHealth() > 250) {
            if(rc.canUpgradeTower(rc.getLocation())) {
                rc.upgradeTower(rc.getLocation());
            } else {
                attack(rc);
                return;
            }
        }

        int totalUnits = numSoldier + numMopper + numSplasher;

        if(rc.canUpgradeTower(rc.getLocation()) && totalUnits % 10 == 0 && totalUnits != 0) {
            rc.upgradeTower(rc.getLocation());
            System.out.println("Upgraded !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!" + rc.getID());
        } else {

            buildRobots(rc, nextLoc);
        }

        // Read incoming messages
        messageMethod(rc);

        attack(rc);
    }

    private static void messageMethod(RobotController rc) throws GameActionException {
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
    }

    private static MapLocation getNextBuildLocation(RobotController rc) {
        // Pick a direction to build in.
        Direction dir = directions[rng.nextInt(directions.length)];
        return rc.getLocation().add(dir);
    }

    private static void buildRobots(RobotController rc, MapLocation nextLoc) throws GameActionException {
        int totalUnits = numSoldier + numMopper + numSplasher;

        MapLocation[] identifiedLoc = new MapLocation[3];
        identifiedLoc[0] = Utils.getHorizontalSymmetricalLocation(rc.getLocation(), map);
        identifiedLoc[1] = Utils.getRotationalSymmetricalLocation(rc.getLocation(), map);
        identifiedLoc[2] = Utils.getVerticalSymmetricalLocation(rc.getLocation(), map);

        int[] encoded = new int[3];
        encoded[0] = (identifiedLoc[0].x << 26) | (identifiedLoc[0].y << 20) | 0b100;
        encoded[1] = (identifiedLoc[1].x << 26) | (identifiedLoc[1].y << 20) | 0b100;
        encoded[2] = (identifiedLoc[2].x << 26) | (identifiedLoc[2].y << 20) | 0b100;

        // Determine the next unit type based on the ratio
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
                    double correction =  -((double) rc.getMapHeight() + rc.getMapWidth()) / 50 + ((double) rc.getRoundNum()) / 2000;
                    if (r < 0.3 + correction) {
                        for (int i : encoded) {
                            if (rc.canSendMessage(nextLoc, i)) {
                                rc.sendMessage(nextLoc, i);
                            }
                        }
                    } else if (r < 0.65) {
                        if(rc.canSendMessage(nextLoc, 0b1 << 23)) {
                            rc.sendMessage(nextLoc, 0b1 << 23);
                        }
                    } else if (r < 0.75) {
                        if(rc.canSendMessage(nextLoc, 0b1 << 22)) {
                            //rc.sendMessage(nextLoc, 0b1 << 22);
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

    private static void runDefenseTower(RobotController rc) throws GameActionException {
        if(rc.getPaint() >= 300) {
            buildRobots(rc, getNextBuildLocation(rc));
        } else if(rc.canUpgradeTower(rc.getLocation())) {
            rc.upgradeTower(rc.getLocation());
        }
        attack(rc);
        messageMethod(rc);
    }

    private static void runDefenseTowerLvl3(RobotController rc) throws GameActionException {
        if(rc.getPaint() >= 300) {
            buildRobots(rc, getNextBuildLocation(rc));
        }
        attack(rc);
        messageMethod(rc);
    }

    private static void runMoneyTower(RobotController rc) throws GameActionException {
        if(rc.getPaint() >= 300) {
            buildRobots(rc, getNextBuildLocation(rc));
        } else if(rc.canUpgradeTower(rc.getLocation())) {
            rc.upgradeTower(rc.getLocation());
        }
        attack(rc);
        messageMethod(rc);
    }

    private static void runMoneyTowerLvl3(RobotController rc) throws GameActionException {
        if(rc.getPaint() >= 300) {
            buildRobots(rc, getNextBuildLocation(rc));
        }
        attack(rc);
        messageMethod(rc);
    }

    private static void attack(RobotController rc) throws GameActionException {
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        for (RobotInfo enemyRobot : enemyRobots) {
            MapLocation loc = enemyRobot.getLocation();
            if (rc.canAttack(loc)) {
                rc.attack(loc);
                break;
            }
        }
    }
}

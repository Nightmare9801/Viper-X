package ViperX;

// first 16 bits => walls
// next 1 bit => Is ruin present
// next 1 bit => Number of friendly tower present
// next 1 bit => Number of Enemy tower present
// next 2 bits => Types of Friendly tower present in 2 bits each
// next 2 bits => Types of Enemy tower present in 2 bits each
// next 1 bit => Enemy Infestation
// next 3 bit => Enemy Infestation level


import battlecode.common.MapInfo;
import battlecode.common.MapLocation;

public class Sector {
    int info = 0;
    short round = -1;
    public Sector(MapInfo[] area, boolean isEnemyInfestation, boolean enemnyInfestationLvl) {
        boolean containsRuin = false;
        MapInfo ruinInfo = null;
        short wall = 0;
        for(MapInfo mi : area) {
            if (mi.isWall()) {

                //wall |=
            }
        }
    }
}

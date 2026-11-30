package com.theysix.tsxmas;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DungeonSpawnsTest {
    @TempDir Path dir;
    @Test void numberedCentersPersistAndUpdateWithoutLosingOthers() throws Exception {
        var store=new DungeonSpawns(dir);
        var first=new DungeonSpawns.Point("dungeon",21.5,56,11.5,90);
        store.put(1,first);store.put(70,first);store.radius(2);
        var updated=new DungeonSpawns.Point("dungeon",30.5,56,14.5,180);
        store.put(1,updated);
        var loaded=new DungeonSpawns(dir).load();
        assertEquals(2,loaded.radius());assertEquals(2,loaded.points().size());
        assertEquals(updated,loaded.points().get(1));assertEquals(first,loaded.points().get(70));
        store.remove(1);assertEquals(Set.of(70),store.load().points().keySet());
    }
    @Test void invalidIdsAndCoordinatesAreRejected() {
        for(String id:List.of("0","71","-1","01","1.0","one"))assertThrows(IllegalArgumentException.class,()->DungeonSpawns.id(id));
        assertEquals(70,DungeonSpawns.id("70"));
        assertThrows(IllegalArgumentException.class,()->new DungeonSpawns.Point("dungeon",Double.NaN,56,11,0));
        assertThrows(IllegalArgumentException.class,()->new DungeonSpawns.Point("dungeon",21,56,Double.POSITIVE_INFINITY,0));
        assertThrows(IllegalArgumentException.class,()->DungeonSpawns.offsets(4));
    }
    @Test void squareRadiusMatchesRequestedFootprint() {
        assertEquals(49,DungeonSpawns.offsets(3).size());
        assertEquals(25,DungeonSpawns.offsets(2).size());
        assertEquals(1,DungeonSpawns.offsets(0).size());
        assertTrue(DungeonSpawns.offsets(3).stream().allMatch(o->Math.abs(o[0])<=3&&Math.abs(o[1])<=3));
    }
    @Test void malformedExistingFileIsNotSilentlyOverwritten() throws Exception {
        Path file=dir.resolve("dungeon-spawns.yml");
        String original="schema-version: 1\nradius: 3\npoints:\n  '71': {}\n";
        Files.writeString(file,original);
        assertThrows(IllegalArgumentException.class,()->new DungeonSpawns(dir).put(1,new DungeonSpawns.Point("dungeon",21,56,11,0)));
        assertEquals(original,Files.readString(file));
    }
}

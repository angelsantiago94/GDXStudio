package com.gdxstudio.plugin.map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MapConnectionsTest {
    @Test
    void reportsBrokenDoorDestinations(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("pueblo.tmx"), """
                <map version="1.10" orientation="orthogonal" width="2" height="2"
                     tilewidth="32" tileheight="32">
                  <objectgroup id="1" name="eventos" width="2" height="2">
                    <object id="1" x="32" y="32" width="32" height="32">
                      <properties>
                        <property name="type" value="door"/>
                        <property name="targetMap" value="ruta1"/>
                        <property name="targetX" value="1"/>
                        <property name="targetY" value="1"/>
                      </properties>
                    </object>
                    <object id="2" x="0" y="0" width="32" height="32">
                      <properties>
                        <property name="type" value="door"/>
                        <property name="targetMap" value="inexistente"/>
                      </properties>
                    </object>
                  </objectgroup>
                </map>
                """);
        Files.writeString(dir.resolve("ruta1.tmx"), """
                <map version="1.10" orientation="orthogonal" width="2" height="2"
                     tilewidth="32" tileheight="32"></map>
                """);
        MapConnections.Report report = MapConnections.scan(dir);
        assertEquals(2, report.maps().size());
        assertEquals(2, report.connections().size());
        assertEquals(java.util.List.of("pueblo -> inexistente"), report.broken());
    }
}

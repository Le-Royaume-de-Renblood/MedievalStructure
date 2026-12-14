package fr.renblood.medievalstructures.command;

import com.google.gson.JsonObject;
import fr.renblood.medievalstructures.block.entity.ExplorationHallBlockEntity;
import fr.renblood.medievalstructures.inn.InnManager;
import fr.renblood.medievalstructures.inn.InnMenuEntry;
import fr.renblood.medievalstructures.manager.ExplorationManager;
import fr.renblood.medievalstructures.manager.InnCustomerManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

public final class StudioInspector {
    private StudioInspector() {}
    public static String probe(MinecraftServer server, JsonObject request) throws ReflectiveOperationException {
        var level = server.overworld();
        String id = request.get("id").getAsString();
        if ("inn".equals(request.get("kind").getAsString())) {
            var inn = InnManager.get(level).getInn(id);
            if (inn == null) return "error|Auberge inconnue";
            String counts = inn.countMenuType(InnMenuEntry.Type.DISH) + "/4 plats · "
                    + inn.countMenuType(InnMenuEntry.Type.DRINK) + "/2 boissons · "
                    + inn.countMenuType(InnMenuEntry.Type.STARTER) + "/2 entrées";
            if (!inn.canReceiveCustomers()) return "error|" + InnCustomerManager.status(inn,level) + " " + counts;
            var route = new JsonObject();
            route.addProperty("kind","menu");
            route.addProperty("id",inn.getCustomerRouteId());
            var bridge = Class.forName("fr.renblood.npcshopkeeper.command.StudioInspector")
                    .getMethod("probe",MinecraftServer.class,JsonObject.class);
            String result = (String) bridge.invoke(null,server,route);
            return result + " · " + counts + " · " + InnCustomerManager.status(inn,level);
        }
        String[] parts = id.replaceAll("[xXyYzZ]:","").trim().split("\\s+");
        if (parts.length != 3) return "error|Coordonnées X Y Z attendues";
        BlockPos pos = new BlockPos(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
        if (!level.hasChunkAt(pos)) return "unloaded|Hall non chargé";
        if (!(level.getBlockEntity(pos) instanceof ExplorationHallBlockEntity hall)) return "error|Aucun hall à ces coordonnées";
        var manager = ExplorationManager.get(level);
        var status = manager.status(pos,new java.util.UUID(0,0));
        if (!status.phase().isBlank()) return "error|Hall occupé · " + status.phase() + " · " + status.seconds() + " s";
        if (hall.isWaitingForPlayers()) return "error|Des invitations sont en cours";
        return "ok|Hall disponible · niveau " + hall.getHallLevel() + " · " + hall.getSavedConfigs().size()
                + " préparations · incidents du monde " + manager.retainedChestPage(1).total();
    }
}

package newhorizon.content.blocks;

import newhorizon.expand.block.production.drill.*;

public class ProductionBlocks {
    public static AdaptDrill resonanceMiningFacility, beamMiningFacility, implosionMiningFacility, stackDrill;

    public static DrillModule speedModule, refineModule, deliveryModule;

    public static void load(){
        resonanceMiningFacility = new ResonanceDrill();
        beamMiningFacility = new BeamDrill();
        implosionMiningFacility = new ImplosionDrill();
        stackDrill = new StackDrill("stack-drill");

        speedModule = new SpeedModule();
        refineModule = new RefineModule();
        deliveryModule = new DeliveryModule();
    }
}

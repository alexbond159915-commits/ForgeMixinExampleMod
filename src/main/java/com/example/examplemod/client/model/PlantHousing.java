package com.example.examplemod.client.model;

import com.example.examplemod.plant.MachineLayout;
import com.example.examplemod.plant.Plant;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.EnumMap;

import static com.example.examplemod.client.model.IndustrialMesh.*;
import static com.example.examplemod.plant.Plant.*;

/**
 * Each occupied cell contributes hardware to a common chassis. X points to
 * the operator's left, positive Z runs into the machine. Keep empty service
 * channels free for pipes, especially the space behind the controller.
 */
@SideOnly(Side.CLIENT)
public final class PlantHousing {
    private static final EnumMap<Plant,PlantHousing> DESIGNS=new EnumMap<>(Plant.class);
    private final IndustrialMesh m=new IndustrialMesh();
    private final Plant unit;
    private final int enamel;
    private IndustrialMesh rotor;
    private double hubX,hubY,hubZ;

    public static void render(Plant unit,float drive) {
        if (unit==SERIES_WORKS) { WorksModel.render(drive); return; }
        if (unit==QUARRY) { GantryModel.render(drive); return; }
        PlantHousing model=DESIGNS.computeIfAbsent(unit,PlantHousing::new);
        model.m.draw();
        if (model.rotor==null) return;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(model.hubX,model.hubY,model.hubZ);
            GlStateManager.rotate(drive*11.25F,0,0,1);
            model.rotor.draw();
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private PlantHousing(Plant unit) {
        this.unit=unit;
        enamel=paint(unit);
        for (MachineLayout.Cell c:unit.layout.cells) {
            double x=-c.x,z=c.z;
            switch (c.symbol) {
                case 'B': case 'S': foundation(x,c.y,z); break;
                case 'H': exchanger(x,c.y,z); break;
                case 'V': receiver(x,c.y,z); break;
                case 'K': piston(x,z); break;
                case 'T': tower(c.y); break;
                case 'G': sightGlass(); break;
                case 'J': jacket(z); break;
                case 'O': pressureBody(); break;
                case 'A': mixer(); break;
                case 'R': condenser(x,c.y,z); break;
                case 'L': tray(c.y); break;
                case 'U': trestle(c.y); break;
                // The controller, welds, vacuum pump and air regulator stay selectable
                // with their own models. The animated assembly line owns its frame.
                default: break;
            }
        }
        finishLayout();
        m.finish();
    }

    private static int paint(Plant kind) {
        switch (kind) {
            case CRYOCOOLER: case AIR_SEPARATOR: case CRYSTALLIZER: case PM_TURBINE:
            case COOLING_TOWER: case WASHER: case HIGH_SPEED_CENTRIFUGE: return ICE;
            case FILTER_PRESS: case MAGNETIC_SEPARATOR: case POLYCONDENSER: case LAB_BENCH:
            case ELECTROLYZER: case STIRRED_REACTOR: case FLOW_REACTOR: case MEMBRANE_UNIT:
            case ORGANIC_SYNTHESIZER: case SOLVENT_EXTRACTOR: return TEAL;
            case LAMINATOR: case CHIP_FAB: case PRECISION_FAB: case POLYMER_REACTOR:
            case AROMATIC_REACTOR: case BALL_MILL: case STEAM_TURBINE: return NAVY;
            case ARC_FURNACE: case SUPERHEATER: case CATALYTIC_REFORMER:
            case MAGNETIZER: case HYDROLYSIS_REACTOR: return RED;
            default: return OLIVE;
        }
    }

    private void foundation(double x,int y,double z) {
        if (unit==RESEARCH_LAB) {
            lab(x,y);
            return;
        }
        if (y>0) {
            if (unit==JAW_CRUSHER) hopper();
            else if (unit==VIBRATING_SCREEN) sieve();
            else if (unit==WASHER) washer();
            else if (unit==ARC_FURNACE) electrode(x,z);
            else if (unit.layout==MachineLayout.TURBINE) alternator(x,z);
            else canopy(x,y,z);
            return;
        }
        // Continuous I-beams, rubber pads and a recessed service cabinet.
        m.box(BLACK,x,.082,z,.82,.16,.82);
        m.box(FRAME,x,.193,z,.994,.12,.968);
        m.box(STEEL,x,.26,z,.985,.032,.93);
        m.box(FRAME,x,.934,z,.995,.132,.985);
        m.box(BLACK,x,.86,z,.929,.058,.92);
        if (unit.layout==MachineLayout.BENCH) {
            workbench(x);
            return;
        }
        m.box(enamel,x,.56,z,.878,.62,.866);
        if (unit==PRECISION_FAB || unit==CHIP_FAB) {
            for (int s:new int[]{-1,1}) {
                m.box(STEEL,x,.558,z+s*.447,.864,.565,.066);
                m.box(FRAME,x+s*.238,.666,z+s*.483,.252,.037,.018);
                m.box(TEAL,x,.349,z+s*.482,.801,.046,.017);
            }
            return;
        }
        for (int i:new int[]{-1,1}) {
            m.box(FRAME,x+i*.419,.564,z,.083,.602,.925);
            m.box(BLACK,x,.55,z+i*.438,.64,.405,.037);
            for (int j=0;j<4;j++)
                m.box(STEEL,x,.405+.093*j,z+i*.458,.55,.038,.033);
            m.box(GOLD,x,.773,z+i*.439,.62,.042,.024);
        }
    }

    // Three cabinets with a rotating sample carousel and four colour-coded pack readers.
    private void lab(double x,int y) {
        if (y==0) {
            m.box(BLACK,x,.081,0,.842,.162,.784);
            m.box(FRAME,x,.52,0,.978,.819,.952);
            for (int n=0;n<3;n++) {
                m.box(STEEL,x,.26+n*.236,-.464,.853,.205,.048);
                m.box(BLACK,x,.30+n*.236,-.487,.258,.047,.021);
            }
            m.box(TEAL,x,.95,0,.994,.099,.993);
            return;
        }
        m.box(FRAME,x,1.485,.36,.991,.976,.25);
        m.box(STEEL,x,1.938,0,.996,.112,.963);
        m.box(BLACK,x,1.095,0,.994,.188,.943);
        if (x==0) {
            m.drum(TEAL,0,1.532,-.259,.278,.369);
            m.drum(STEEL,0,1.532,-.311,-.256,.309);
            m.drum(BLACK,0,1.532,-.349,-.306,.274);
            wheel(0,1.532,-.384,.222);
            return;
        }
        for (int s:new int[]{-1,1}) {
            double at=x+s*.203;
            int color=x>0?(s>0?RED:0x50DA94):(s>0?0x59ADFF:GOLD);
            m.post(FRAME,at,0,1.177,1.299,.181);
            m.post(color,at,0,1.295,1.705,.127);
            m.post(STEEL,at,0,1.701,1.775,.148);
            m.post(BLACK,at,0,1.773,1.898,.061);
            m.box(color,at,1.098,-.479,.269,.069,.032);
            m.box(CREAM,at+.049,1.535,-.117,.027,.207,.03);
        }
        m.box(FRAME,x*1.442,1.529,0,.092,.776,.889);
    }

    private void workbench(double x) {
        // The working volume is between the upper and lower rails.
        if (unit==BALL_MILL) {
            m.shaft(BLACK,x-.472,x+.472,.565,0,.224);
            m.shaft(STEEL,x-.34,x+.34,.565,0,.304);
            for (int i=-1;i<=1;i++) m.shaft(i==0?enamel:FRAME,x+i*.27-.037,x+i*.27+.037,.565,0,.326);
        } else if (unit==MAGNETIC_SEPARATOR) {
            m.box(BLACK,x,.527,0,.93,.29,.71);
            for (int i=-2;i<=2;i++) m.drum(i==0?enamel:STEEL,x+i*.184,.53,-.39,.39,.09);
            m.box(x>0?RED:NAVY,x,.756,0,.88,.141,.825);
        } else if (unit==MAGNETIZER) {
            m.box(FRAME,x,.554,.277,.84,.584,.222);
            m.shaft(BLACK,x-.44,x+.44,.563,-.069,.214);
            for (int i=-3;i<=3;i++) m.shaft(COPPER,x+i*.106-.04,x+i*.106+.04,.563,-.069,.257);
        } else {
            m.box(TEAL,x,.55,0,.87,.61,.858);
            for (int i=-1;i<=1;i++) {
                m.box(STEEL,x,.55+i*.19,-.437,.79,.157,.046);
                m.box(BLACK,x,.565+i*.19,-.473,.282,.043,.039);
            }
            m.box(CREAM,x,.984,0,.96,.031,.91);
        }
        for (int i:new int[]{-1,1}) m.box(FRAME,x+i*.444,.558,.378,.087,.612,.107);
    }

    private void hopper() {
        m.box(BLACK,0,1.08,0,.884,.16,.92);
        for (int s:new int[]{-1,1}) {
            m.brace(STEEL,s*.193,1.24,s*.423,1.87,.04,.091,.75);
            m.drum(FRAME,s*.202,1.245,-.399,.404,.186);
            m.drum(GOLD,s*.202,1.245,-.46,-.395,.092);
            for (int j=0;j<4;j++) m.box(OLIVE,0,1.42+.128*j,s*.377,.52+.105*j,.134,.083);
            m.box(FRAME,0,1.903,s*.429,.95,.1,.093);
            m.box(FRAME,s*.431,1.903,0,.091,.1,.785);
        }
        m.box(BLACK,0,1.454,0,.49,.032,.656);
        hazard(0,1.786,-.43,.79);
    }

    private void sieve() {
        for (int i:new int[]{-1,1}) for (int j:new int[]{-1,1})
            m.post(BLACK,i*.37,j*.34,1,1.893,.055);
        for (int h=0;h<3;h++) {
            double y=1.177+h*.286;
            m.box(h==1?GOLD:FRAME,0,y,0,.954,.124,.899);
            for (int i=-3;i<=3;i++) m.box(STEEL,i*.116,y+.076,0,.052,.044,.78);
        }
    }

    private void washer() {
        m.box(TEAL,0,1.458,.082,.92,.916,.701);
        m.drum(BLACK,0,1.454,-.37,-.232,.42);
        m.drum(STEEL,0,1.454,-.412,-.355,.38);
        m.drum(NAVY,0,1.454,-.432,-.407,.31);
        wheel(0,1.454,-.445,.263);
        m.box(FRAME,0,1.942,.08,.966,.095,.815);
    }

    private void electrode(double x,double z) {
        m.box(FRAME,x,1.11,z,.952,.207,.918);
        m.post(RED,x,z,1.185,1.712,.38);
        m.post(BLACK,x,z,1.635,1.79,.43);
        for (int i=-1;i<=1;i++) {
            m.post(BLACK,x+.225*i,z,1.74,1.987,.081);
            m.post(COPPER,x+.225*i,z,1.843,1.903,.103);
        }
        hazard(x,1.112,z-.477,.804);
    }

    private void alternator(double x,double z) {
        m.box(FRAME,x,1.103,z,.963,.205,.937);
        m.drum(BLACK,x,1.492,z-.719,z+.356,.201);
        m.drum(enamel,x,1.492,z-.352,z+.314,.368);
        for (int i=0;i<5;i++) {
            double at=z-.324+i*.143;
            m.drum(FRAME,x,1.492,at,at+.049,.403);
        }
        m.drum(STEEL,x,1.492,z+.316,z+.401,.315);
        m.drum(BLACK,x,1.492,z+.397,z+.437,.184);
        m.box(FRAME,x,1.887,z,.366,.132,.467);
        m.box(GOLD,x,1.963,z,.268,.043,.348);
    }

    private void canopy(double x,double y,double z) {
        for (int s:new int[]{-1,1}) m.box(STEEL,x+.405*s,y+.39,z,.096,.78,.85);
        m.box(NAVY,x,y+.48,z,.82,.838,.772);
        m.box(BLACK,x,y+.705,z,.943,.086,.943);
        m.box(STEEL,x,y+.845,z,.995,.216,.993);
        m.box(FRAME,x,y+.955,z,.694,.029,.722);
        for (int j=-2;j<=2;j++) m.box(BLACK,x,y+.978,z+j*.119,.614,.026,.067);
        for (int s:new int[]{-1,1}) {
            m.box(BLACK,x,y+.352,z+s*.39,.71,.386,.033);
            m.box(TEAL,x,y+.352,z+s*.41,.638,.315,.026);
            m.box(ICE,x-.183,y+.452,z+s*.428,.195,.026,.014);
        }
    }

    private void hazard(double x,double y,double z,double width) {
        m.box(BLACK,x,y,z,width,.121,.023);
        for (int i=-2;i<=2;i++)
            m.brace(GOLD,x+(i-.19)*width*.177,y-.046,x+(i+.19)*width*.177,y+.046,z-.014,.055,.01);
    }

    private void wheel(double x,double y,double z,double radius) {
        hubX=x;
        hubY=y;
        hubZ=z;
        rotor=new IndustrialMesh();
        for (int i=0;i<6;i++) {
            double a=i*Math.PI/3;
            rotor.brace(i==0?GOLD:STEEL,0,0,radius*Math.cos(a),radius*Math.sin(a),0,radius*.285,.044);
        }
        rotor.drum(FRAME,0,0,-.041,.039,radius*.31);
        rotor.finish();
    }

    private void exchanger(double x,double y,double z) {
        if (unit==CRYSTALLIZER || unit==ELECTROLYZER) {
            bath(x,z);
            return;
        }
        if ((unit==PRECISION_FAB || unit==CHIP_FAB) && z==0) {
            m.box(STEEL,x,1.49,.08,.986,.984,.823);
            m.box(FRAME,x,1.189,-.39,.985,.379,.201);
            m.box(BLACK,x,1.656,-.36,.989,.568,.105);
            for (int i:new int[]{-1,1}) m.box(STEEL,x+i*.453,1.666,-.416,.061,.633,.124);
            if (x==0) {
                m.drum(NAVY,0,1.67,-.438,-.405,.253);
                wheel(0,1.67,-.455,.216);
            } else {
                m.box(TEAL,x,1.676,-.428,.775,.43,.037);
                for (int i=-1;i<=1;i++) m.box(ICE,x,1.685+i*.094,-.454,.59,.041,.013);
                m.box(GOLD,x,1.268,-.49,.54,.041,.014);
            }
            return;
        }
        if (unit.layout==MachineLayout.TURBINE && z==0) {
            // Split casing, stepped inlet, shaft and alternator at opposite ends.
            double centre=y+.483;
            m.shaft(BLACK,x-.499,x+.499,centre,0,.196);
            double radius=x==0?.433:x<0?.347:.292;
            m.shaft(x==0?STEEL:enamel,x-.422,x+.422,centre,0,radius);
            for (int i:new int[]{-1,1}) {
                double end=x+i*.413;
                m.shaft(FRAME,end-.046,end+.046,centre,0,radius+.035);
                m.box(FRAME,x+i*.32,1.129,0,.106,.251,.674);
            }
            if (x==0) {
                m.drum(BLACK,0,centre,-.447,-.293,.338);
                wheel(0,centre,-.456,.293);
            } else {
                for (int i=-2;i<=2;i++)
                    m.shaft(x<0?FRAME:COPPER,x+i*.126-.024,x+i*.126+.024,centre,0,radius+.016);
            }
            return;
        }
        if (unit==HIGH_SPEED_CENTRIFUGE && z==0) {
            m.box(FRAME,x,1.105,0,.99,.211,.968);
            m.taper(STEEL,x,0,1.214,1.538,.224,.437);
            m.post(NAVY,x,0,1.538,1.871,.437);
            m.post(STEEL,x,0,1.872,1.96,.452);
            m.post(BLACK,x,0,1.96,1.993,.291);
            return;
        }
        if (unit==LAMINATOR && z==0) {
            for (int i=0;i<2;i++) {
                m.shaft(STEEL,x-.48,x+.48,1.281+i*.414,0,.192);
                m.shaft(FRAME,x-.5,x+.5,1.281+i*.414,0,.088);
            }
            for (int i:new int[]{-1,1}) m.box(NAVY,x+.43*i,1.5,0,.113,.99,.708);
            m.box(GOLD,x,1.926,0,.977,.089,.634);
            return;
        }
        if (unit==ALTERNATOR) {
            m.drum(enamel,0,1.489,-.36,.42,.45);
            m.drum(STEEL,0,1.489,-.39,-.352,.415);
            m.drum(BLACK,0,1.489,-.413,-.38,.354);
            wheel(0,1.489,-.443,.306);
            m.box(FRAME,0,1.076,0,.926,.161,.913);
            return;
        }
        m.box(FRAME,x,y+.094,z,.969,.188,.973);
        m.box(BLACK,x,y+.532,z,.779,.763,.672);
        for (int i=-3;i<=3;i++)
            m.box(unit==SUPERHEATER?COPPER:STEEL,x+i*.119,y+.537,z,.053,.71,.808);
        for (int i:new int[]{-1,1}) {
            m.box(enamel,x+i*.436,y+.54,z,.094,.743,.87);
            m.box(FRAME,x,y+.54,z+i*.409,.967,.071,.053);
        }
        m.box(enamel,x,y+.927,z,.973,.128,.932);
        if (unit==SUPERHEATER || unit==CRYOCOOLER) {
            for (int i=-1;i<=1;i++) m.shaft(unit==SUPERHEATER?RED:ICE,x-.393,x+.393,y+.55+i*.218,z-.441,.052);
        }
    }

    private void bath(double x,double z) {
        m.box(FRAME,x,1.094,z,.976,.188,.973);
        if (unit==CRYSTALLIZER) {
            m.taper(STEEL,x,z,1.187,1.511,.248,.433);
            m.post(TEAL,x,z,1.507,1.808,.434);
            m.post(STEEL,x,z,1.813,1.884,.459);
            m.post(ICE,x,z,1.881,1.894,.387);
            for (int i=-1;i<=1;i++)
                m.taper(CREAM,x+.166*i,z+i*.102,1.893,i==0?1.994:1.955,.084,.023);
        } else {
            m.box(TEAL,x,1.416,z,.892,.511,.864);
            m.box(BLACK,x,1.706,z,.953,.084,.944);
            for (int i=-3;i<=3;i++)
                m.box(i%2==0?FRAME:STEEL,x+i*.121,1.84,z,.073,.214,.816);
            for (int i:new int[]{-1,1})
                m.box(COPPER,x,1.938,z+i*.261,.988,.084,.085);
        }
    }

    private void receiver(double x,double y,double z) {
        if (unit==AUTOCLAVE || unit==CHEMICAL_REACTOR || unit==MEMBRANE_UNIT) {
            m.box(FRAME,x,y+.105,z,.958,.209,.897);
            if (unit==AUTOCLAVE) {
                m.drum(STEEL,x,y+.535,z-.359,z+.414,.433);
                m.drum(FRAME,x,y+.535,z-.446,z-.346,.45);
                m.drum(OLIVE,x,y+.535,z-.464,z-.439,.342);
                for (int j=0;j<6;j++) {
                    double a=j*Math.PI/3;
                    m.drum(STEEL,x+.387*Math.cos(a),y+.535+.387*Math.sin(a),z-.492,z-.441,.036);
                }
                m.drum(RED,x,y+.535,z-.481,z-.464,.143);
            } else {
                m.post(STEEL,x,z,y+.174,y+.715,.363);
                m.post(enamel,x,z,y+.623,y+.722,.406);
                m.taper(STEEL,x,z,y+.718,y+.864,.379,.142);
                m.post(FRAME,x,z,y+.863,y+.979,.128);
            }
            return;
        }
        m.box(FRAME,x,y+.06,z,.918,.12,.924);
        for (int i:new int[]{-1,1}) {
            double at=x+i*.219;
            m.post(STEEL,at,z,y+.11,y+.798,.203);
            m.taper(enamel,at,z,y+.797,y+.899,.203,.097);
            m.post(BLACK,at,z,y+.898,y+.98,.081);
            for (int j=0;j<2;j++) m.post(FRAME,at,z,y+.202+j*.439,y+.273+j*.439,.212);
        }
        m.shaft(enamel,x-.299,x+.299,y+.94,z,.05);
        m.box(FRAME,x,y+.502,z+.295,.833,.099,.23);
    }

    private void piston(double x,double z) {
        // Leave the front 0.18 blocks clear for the three live slider cranks.
        m.box(FRAME,x,1.143,z+.048,.954,.288,.757);
        m.box(BLACK,x,1.469,z+.079,.796,.633,.801);
        m.post(OLIVE,x,z+.062,1.435,1.923,.36);
        for (int j=0;j<4;j++) m.post(STEEL,x,z+.062,1.513+j*.109,1.553+j*.109,.377);
        m.box(FRAME,x,1.944,z+.061,.855,.103,.794);
    }

    private void tower(int y) {
        if (unit==COOLING_TOWER) {
            m.taper(STEEL,0,0,y,y+.97,y==1?.476:.303,y==1?.303:.422);
            m.post(FRAME,0,0,y+.947,y+.996,y==1?.33:.457);
            if (y==2) m.post(BLACK,0,0,2.994,2.999,.392);
            else for (int i=0;i<8;i++) {
                double a=i*Math.PI/4;
                m.post(FRAME,.448*Math.cos(a),.448*Math.sin(a),1,1.221,.046);
            }
            return;
        }
        if (unit==FILTER_PRESS) {
            m.box(FRAME,0,1.104,0,.978,.208,.873);
            for (int j=-3;j<=3;j++) m.box((j&1)==0?TEAL:STEEL,j*.124,1.534,0,.088,.716,.724);
            for (int j:new int[]{-1,1}) for (int k:new int[]{-1,1})
                m.shaft(BLACK,-.48,.48,1.538+j*.238,k*.37,.044);
            return;
        }
        if (unit==CENTRIFUGE || unit==FLOTATION_CELL) {
            m.taper(enamel,0,0,1,1.637,.296,.456);
            m.post(STEEL,0,0,1.64,1.888,.456);
            m.post(BLACK,0,0,1.889,1.933,.479);
            if (unit==CENTRIFUGE) m.taper(STEEL,0,0,1.93,1.997,.441,.31);
            else {
                m.post(TEAL,0,0,1.93,1.942,.409);
                m.box(FRAME,0,1.961,0,.94,.068,.128);
            }
            return;
        }
        boolean top=y==unit.layout.height-1;
        double r=unit==ABSORBER || unit==AIR_SEPARATOR?.251:.35;
        double x=r<.3?.174:.047;
        m.post(STEEL,x,0,y,y+(top?.733:1),r);
        m.post(FRAME,x,0,y,y+.084,r+.055);
        m.post(enamel,x,0,y+.514,y+.65,r+.023);
        if (top) {
            m.taper(STEEL,x,0,y+.733,y+.882,r,.134);
            m.post(FRAME,x,0,y+.882,y+.985,.138);
        }
        double pipe=r<.3?.122:.068;
        double riser=r<.3?-.329:-.364;
        m.post(enamel,riser,0,y,y+(top?.915:1),pipe);
        m.post(FRAME,riser,0,y+.312,y+.402,pipe+.035);
        m.shaft(STEEL,riser,.051,y+(top?.847:.227),0,.053);
        if (unit==DISTILLER || unit==EVAPORATOR || unit==FRACTIONATOR) {
            for (int i=0;i<3;i++) m.post(unit==EVAPORATOR?COPPER:FRAME,x,0,y+.187+i*.115,y+.23+i*.115,r+.02);
        }
        if (unit==FLOW_REACTOR || unit==POLYMER_REACTOR || unit==SOLVENT_EXTRACTOR) {
            m.box(BLACK,x,y+.393,-.358,.162,.502,.065);
            m.box(ICE,x,y+.414,-.394,.078,.405,.021);
        }
    }

    private void sightGlass() {
        // The impeller and translucent liquid are drawn by ReactionVesselModel.
        m.box(FRAME,0,1.042,0,.917,.084,.917);
        m.box(STEEL,0,1.101,0,.851,.034,.851);
        m.box(STEEL,0,1.895,0,.851,.041,.851);
        m.box(FRAME,0,1.957,0,.903,.086,.903);
        for (int i:new int[]{-1,1}) for (int j:new int[]{-1,1}) {
            m.post(STEEL,.396*i,.396*j,1.052,1.959,.035);
            m.post(enamel,.396*i,.396*j,1.103,1.19,.049);
        }
        for (int i=0;i<=8;i++)
            m.box(CREAM,-.353,1.23+i*.072,-.429,i%4==0?.122:.072,.019,.016);
    }

    private void pressureBody() {
        if (unit==INDUSTRIAL_EXTRUDER) {
            m.shaft(FRAME,-.5,.5,1.427,0,.319);
            for (int j=-2;j<=2;j++) m.shaft(j==0?RED:STEEL,.183*j-.061,.183*j+.061,1.427,0,.391);
            m.box(BLACK,0,1.074,0,.919,.144,.86);
            return;
        }
        m.post(STEEL,0,0,1,2,.392);
        for (int i=0;i<=2;i++) m.post(i==1?enamel:FRAME,0,0,1.015+i*.424,1.131+i*.424,.456);
        m.drum(BLACK,0,1.519,-.462,-.338,.26);
        m.drum(STEEL,0,1.519,-.49,-.452,.19);
        m.brace(RED,0,1.519,.094,1.591,-.493,.03,.013);
    }

    private void mixer() {
        m.taper(STEEL,0,0,2,2.212,.455,.246);
        m.post(FRAME,0,0,2.206,2.311,.313);
        m.post(enamel,0,0,2.295,2.846,.258);
        for (int i=0;i<10;i++) {
            double a=i*Math.PI/5;
            m.post(FRAME,.266*Math.sin(a),.266*Math.cos(a),2.34,2.812,.033);
        }
        m.post(BLACK,0,0,2.836,2.939,.291);
        m.post(STEEL,0,0,2.939,2.986,.218);
        m.box(FRAME,.304,2.58,0,.22,.289,.28);
        m.box(GOLD,.406,2.58,0,.039,.096,.143);
    }

    private void jacket(double z) {
        if (unit==DIESEL_GENSET) {
            m.shaft(OLIVE,-.5,.5,1.394,0,.353);
            m.box(FRAME,0,1.109,0,.981,.215,.822);
            m.box(RED,0,1.748,0,.842,.132,.529);
            for (int i=-2;i<=2;i++) m.drum(STEEL,i*.169,1.408,-.424,-.311,.072);
            return;
        }
        m.drum(FRAME,0,1.509,z-.705,z+.255,.314);
        for (int i=0;i<5;i++) m.drum(i==0?enamel:STEEL,0,1.509,z-.389+i*.173,z-.297+i*.173,.417);
        m.drum(FRAME,0,1.509,z+.39,z+.439,.342);
        m.drum(enamel,0,1.509,z+.438,z+.465,.187);
        m.shaft(BLACK,-.497,.497,1.51,z,.144);
        if (unit==AROMATIC_REACTOR) m.post(STEEL,0,z,1.781,2,.155);
    }

    private void condenser(double x,double y,double z) {
        m.post(FRAME,x,z,y,y+.12,.434);
        m.taper(STEEL,x,z,y+.12,y+.391,.391,.215);
        for (int i=0;i<2;i++) {
            double at=x+(i==0?-.182:.182);
            m.post(enamel,at,z,y+.327,y+.867,.147);
            for (int j=0;j<3;j++)
                m.post(STEEL,at,z,y+.415+.151*j,y+.467+.151*j,.159);
            m.post(BLACK,at,z,y+.867,y+.975,.074);
        }
        m.shaft(STEEL,x-.211,x+.211,y+.916,z,.056);
        if (unit==OIL_COLUMN) {
            m.post(GOLD,.421,.11,6,6.476,.046);
            m.shaft(GOLD,.177,.465,6.429,.11,.047);
        } else if (unit==POLYCONDENSER) m.shaft(STEEL,x+.288,.031,1.255,0,.065);
    }

    private void tray(double y) {
        m.post(STEEL,0,0,y,y+1,.345);
        m.post(FRAME,0,0,y+.014,y+.104,.406);
        m.post(enamel,0,0,y+.546,y+.629,.357);
        m.post(GOLD,.421,.11,y,y+1,.046);
        m.shaft(FRAME,.256,.459,y+.592,.11,.062);
        // Ladder, landings and handrails stay inside the one-block upper stack.
        for (int s:new int[]{-1,1}) m.box(FRAME,-.194+s*.111,y+.5,-.366,.031,1,.04);
        for (int j=0;j<5;j++) m.box(STEEL,-.194,y+.116+j*.2,-.375,.235,.026,.043);
        if ((int)y%2==1) {
            m.box(FRAME,0,y+.13,0,.981,.062,.987);
            for (int s:new int[]{-1,1}) {
                for (int j:new int[]{-1,1}) m.box(GOLD,.45*s,y+.323,.45*j,.038,.37,.038);
                m.box(GOLD,.45*s,y+.5,0,.043,.039,.932);
            }
            m.box(GOLD,0,y+.5,.45,.94,.037,.04);
        }
    }

    private void trestle(int y) {
        double base=y==1?.439:.313,top=y==1?.313:.167;
        for (int s:new int[]{-1,1}) for (int j:new int[]{-1,1}) {
            m.brace(OLIVE,s*base,y,s*top,y+1,j*.202,.106,.114);
            m.brace(STEEL,s*base,y+.086,-s*top,y+.915,j*.209,.058,.06);
        }
        m.box(FRAME,0,y+.046,0,base*2+.081,.092,.571);
        m.box(FRAME,0,y+.942,0,top*2+.109,.101,.567);
    }

    private void finishLayout() {
        switch (unit.layout) {
            case PILOT: case AIR: case FLOW: case PRESS: case BATH: case RESIN:
            case KETTLE: case VACUUM: case HYDRO: case REFORMER: case FRACTION:
            case AROMATICS: case SYNTHESIS:
                // Corner pipes meet the rear frame around the service opening.
                for (int s:new int[]{-1,1}) {
                    m.box(FRAME,s*.424,.866,.438,.202,.177,.165);
                    m.box(FRAME,s*.595,.866,.581,.294,.177,.171);
                    m.box(enamel,s*.7,.866,.739,.116,.113,.265);
                    if (!unit.windowed()) {
                        m.drum(FRAME,.259*s,1.331,.008,.42,.072);
                        m.shaft(FRAME,s<0?-.491:.216,s<0?-.216:.491,1.331,.413,.074);
                        m.box(enamel,.476*s,1.331,.471,.173,.181,.172);
                        m.box(enamel,.647*s,1.331,.576,.294,.136,.14);
                        m.drum(STEEL,.749*s,1.331,.555,.97,.065);
                    }
                }
                break;
            default: break;
        }
        switch (unit.layout) {
            case PILOT: case PRESS:
                for (int s:new int[]{-1,1}) {
                    m.box(FRAME,.425*s,1.515,-.462,.061,.971,.078);
                    m.box(enamel,0,1.506+s*.397,-.46,.86,.077,.077);
                }
                if (unit==AUTOCLAVE) {
                    for (int s:new int[]{-1,1})
                        m.box(RED,.367*s,1.5,-.467,.047,.741,.058);
                }
                break;
            case CLEAN_ROOM: case LITHO:
                for (int s:new int[]{-1,1})
                    m.box(unit==CHIP_FAB?TEAL:NAVY,0,2.77,s<0?0:unit.layout.depth-1,
                            unit.layout.width-.018,.065,.997);
                break;
            case JACK: case DIESEL: case EXTRUSION:
                for (int s:new int[]{-1,1}) hazard(s,.932,-.493,.825);
                break;
            case CHILLER: case SEPARATOR: case GAS: case ROLLER: case FOUNDRY: case BATH:
            case RESIN: case REFORMER: case HYDRO: case AROMATICS: case SYNTHESIS:
                double back=unit.layout.depth-1;
                m.shaft(FRAME,-1.387,1.387,1.759,back+.425,.066);
                for (int s:new int[]{-1,1}) m.post(enamel,s*1.325,back+.422,.738,1.82,.072);
                break;
            default: break;
        }
    }
}

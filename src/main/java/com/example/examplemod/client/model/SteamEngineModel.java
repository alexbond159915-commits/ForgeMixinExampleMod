package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Horizontal 2 x 2 x 3 engine. The OBJ is authored in blocks, with X along
 * the bed towards the rear, Y up, and Z along the axle towards the crank.
 * The renderer maps this frame onto the controller's facing.
 */
@SideOnly(Side.CLIENT)
public final class SteamEngineModel
{
    public static final SteamEngineModel INSTANCE = new SteamEngineModel();

    private static final ResourceLocation MODEL =
            new ResourceLocation(ExampleMod.MODID,
                    "models/machines/steam_engine.obj");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ExampleMod.MODID,
                    "textures/blocks/steam_engine_materials.png");

    private static final float[][] MATERIAL_TINT = {
            {0.93F, 0.93F, 0.94F}, // graphite steel
            {1.00F, 0.98F, 0.97F}, // painted machinery
            {1.00F, 1.00F, 0.98F}, // machined steel and bolts
            {0.95F, 0.95F, 0.96F}  // black pipe bores / grilles
    };

    // Flywheel and shaft use the same local origin. The rod starts at the
    // crank pin and ends at the piston pin, in the plane outside the rim.
    private static final double WHEEL_X = 0.850D;
    private static final double WHEEL_Y = 1.026D;
    private static final double WHEEL_Z = 1.635D;
    private static final double CRANK_RADIUS = 0.235D;
    private static final double ROD_LENGTH = 1.075D;
    private static final double ROD_Z = 1.902D;
    private static final double PISTON_Z = 1.566D;

    // Each float[8] is x,y,z,u,v,nx,ny,nz for one triangle vertex.
    private Map<String, List<float[]>> mesh;

    public void render(float rotorAngle)
    {
        ensureLoaded();
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        GlStateManager.color(1F, 1F, 1F, 1F);
        renderPart("Base", 0D);

        double theta = Math.toRadians(rotorAngle);
        double crankX = WHEEL_X + CRANK_RADIUS * Math.cos(theta);
        double crankY = WHEEL_Y + CRANK_RADIUS * Math.sin(theta);
        double dy = WHEEL_Y - crankY;
        double dx = Math.sqrt(ROD_LENGTH * ROD_LENGTH - dy * dy);
        double rodAngle = Math.atan2(dy, dx);

        renderMovingPart("Flywheel", WHEEL_X, WHEEL_Y, WHEEL_Z, theta);
        renderMovingPart("Shaft", WHEEL_X, WHEEL_Y, WHEEL_Z, theta);
        renderMovingPart("Transmission", crankX, crankY, ROD_Z, rodAngle);
        renderMovingPart("Piston", crankX + dx, WHEEL_Y, PISTON_Z, 0D);
    }

    private void renderMovingPart(String name, double x, double y, double z, double angle)
    {
        GlStateManager.pushMatrix();
        try
        {
            GlStateManager.translate(x, y, z);
            if (angle != 0D)
            {
                GlStateManager.rotate((float) Math.toDegrees(angle), 0F, 0F, 1F);
            }
            renderPart(name, angle);
        }
        finally
        {
            GlStateManager.popMatrix();
        }
    }

    private void renderPart(String name, double angle)
    {
        List<float[]> vertices = mesh.get(name);
        if (vertices == null || vertices.isEmpty())
        {
            return;
        }

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder builder = tess.getBuffer();
        builder.begin(GL11.GL_TRIANGLES,
                DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);

        // Rotate the directional shading with the normals, so the top of
        // the rim stays lit while the spokes turn under it.
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        for (float[] v : vertices)
        {
            // Four material strips occupy equal quarters of the atlas.
            int material = Math.max(0,
                    Math.min(MATERIAL_TINT.length - 1, (int)(v[3] * 4F)));
            float[] tint = MATERIAL_TINT[material];
            float up = v[5] * sin + v[6] * cos;
            float light = Math.min(1F, 0.87F + 0.16F * up + 0.08F * v[7]);

            builder.pos(v[0], v[1], v[2])
                    .tex(v[3], v[4])
                    .color(tint[0] * light, tint[1] * light,
                            tint[2] * light, 1F)
                    .normal(v[5], v[6], v[7])
                    .endVertex();
        }
        tess.draw();
    }

    private void ensureLoaded()
    {
        if (mesh != null)
        {
            return;
        }
        try
        {
            mesh = parseModel(MODEL);
            for (String part : new String[]{
                    "Base", "Flywheel", "Shaft", "Transmission", "Piston"})
            {
                if (!mesh.containsKey(part) || mesh.get(part).isEmpty())
                {
                    throw new IOException("Missing OBJ group: " + part);
                }
            }
        }
        catch (IOException | RuntimeException e)
        {
            throw new IllegalStateException("Cannot load steam engine OBJ " + MODEL, e);
        }
    }

    public static Map<String, List<float[]>> parseModel(ResourceLocation source) throws IOException
    {
        List<float[]> positions = new ArrayList<float[]>();
        List<float[]> texCoords = new ArrayList<float[]>();
        Map<String, List<float[]>> groups =
                new LinkedHashMap<String, List<float[]>>();
        List<float[]> current = null;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        Minecraft.getMinecraft().getResourceManager()
                                .getResource(source).getInputStream(),
                        StandardCharsets.UTF_8)))
        {
            String line;
            while ((line = reader.readLine()) != null)
            {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#')
                {
                    continue;
                }

                String[] fields = line.split("\\s+");
                if ("v".equals(fields[0]) && fields.length >= 4)
                {
                    positions.add(new float[]{
                            Float.parseFloat(fields[1]),
                            Float.parseFloat(fields[2]),
                            Float.parseFloat(fields[3])});
                }
                else if ("vt".equals(fields[0]) && fields.length >= 3)
                {
                    // OBJ V has bottom origin, Minecraft's texture V has top.
                    texCoords.add(new float[]{
                            Float.parseFloat(fields[1]),
                            1F - Float.parseFloat(fields[2])});
                }
                else if ("o".equals(fields[0]) && fields.length >= 2)
                {
                    String name = fields[1];
                    current = groups.get(name);
                    if (current == null)
                    {
                        current = new ArrayList<float[]>();
                        groups.put(name, current);
                    }
                }
                else if ("f".equals(fields[0]) && fields.length >= 4)
                {
                    if (current == null)
                    {
                        throw new IOException("OBJ face has no named group");
                    }

                    // Triangles (and standard quads via fan triangulation).
                    for (int i = 2; i + 1 < fields.length; i++)
                    {
                        float[][] p = new float[3][];
                        float[][] uv = new float[3][];
                        String[] refs = {fields[1], fields[i], fields[i + 1]};
                        for (int j = 0; j < 3; j++)
                        {
                            String[] indices = refs[j].split("/");
                            p[j] = positions.get(index(indices[0], positions.size()));
                            uv[j] = texCoords.get(index(indices[1], texCoords.size()));
                        }

                        float abx = p[1][0] - p[0][0];
                        float aby = p[1][1] - p[0][1];
                        float abz = p[1][2] - p[0][2];
                        float acx = p[2][0] - p[0][0];
                        float acy = p[2][1] - p[0][1];
                        float acz = p[2][2] - p[0][2];
                        float nx = aby * acz - abz * acy;
                        float ny = abz * acx - abx * acz;
                        float nz = abx * acy - aby * acx;
                        float length = (float) Math.sqrt(nx*nx + ny*ny + nz*nz);
                        if (length > 0.000001F)
                        {
                            nx /= length;
                            ny /= length;
                            nz /= length;
                        }

                        for (int j = 0; j < 3; j++)
                        {
                            current.add(new float[]{
                                    p[j][0], p[j][1], p[j][2],
                                    uv[j][0], uv[j][1], nx, ny, nz});
                        }
                    }
                }
            }
        }
        return groups;
    }

    private static int index(String text, int size)
    {
        int id = Integer.parseInt(text);
        return id > 0 ? id - 1 : size + id;
    }
}

package mathvisualisation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

public final class Canvas implements Disposable {
    public static final Color BG = Color.valueOf("F4F5F0");
    public static final Color PAPER = Color.valueOf("FFFFFF");
    public static final Color INK = Color.valueOf("182C30");
    public static final Color MUTED = Color.valueOf("566A6C");
    public static final Color BORDER = Color.valueOf("DDE4DE");
    public static final Color PLOT_BG = Color.valueOf("F8FAF7");
    public static final Color GRID = Color.valueOf("E1E9E1");
    static final Color AXIS = Color.valueOf("869896");
    public static final Color BLUE = Color.valueOf("3E51C4");
    public static final Color BLUE_WASH = Color.valueOf("EBEEFF");
    public static final Color TEAL = Color.valueOf("0B7869");
    public static final Color TEAL_WASH = Color.valueOf("E9F4EE");
    public static final Color RED = Color.valueOf("B54843");
    static final Color RED_WASH = Color.valueOf("F8DED8");

    public record Face(BitmapFont font) {
        static Face create(int size, int weight) {
            int scale = 2;
            int atlasWidth = 1024;
            var image = new BufferedImage(atlasWidth, atlasWidth, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(java.awt.Color.WHITE);

            var preferred = new Font("Segoe UI", weight, size * scale);
            var fallback = new Font(Font.DIALOG, weight, size * scale);
            var context = graphics.getFontRenderContext();
            var data = new BitmapFont.BitmapFontData();
            data.lineHeight = size * scale * 1.35f;
            data.down = -data.lineHeight;
            data.capHeight = preferred.createGlyphVector(context, "H").getPixelBounds(context, 0, 0).height;
            data.ascent = -data.capHeight;

            var characters = new StringBuilder();
            for (char c = 32; c <= 126; c++) {
                characters.append(c);
            }
            for (char c = 'А'; c <= 'я'; c++) {
                characters.append(c);
            }
            characters.append("Ёё∫²′−→Δ∞Σ≈×·₀≤≥π–—○✓");

            int x = 2;
            int y = 2;
            int rowHeight = 0;
            for (int i = 0; i < characters.length(); i++) {
                char character = characters.charAt(i);
                Font font = preferred.canDisplay(character) ? preferred : fallback;
                GlyphVector vector = font.createGlyphVector(context, new char[]{character});
                var bounds = vector.getPixelBounds(context, 0, 0);

                if (x + bounds.width + 2 >= atlasWidth) {
                    x = 2;
                    y += rowHeight + 4;
                    rowHeight = 0;
                }

                var glyph = new BitmapFont.Glyph();
                glyph.id = character;
                glyph.srcX = x;
                glyph.srcY = y;
                glyph.width = bounds.width;
                glyph.height = bounds.height;
                glyph.xoffset = bounds.x;
                glyph.yoffset = -bounds.y - bounds.height;
                data.descent = Math.min(data.descent, glyph.yoffset);
                glyph.xadvance = Math.round(vector.getGlyphMetrics(0).getAdvance());
                data.setGlyph(character, glyph);

                if (character == ' ') {
                    data.spaceXadvance = glyph.xadvance;
                }
                graphics.drawGlyphVector(vector, x - bounds.x, y - bounds.y);
                x += bounds.width + 4;
                rowHeight = Math.max(rowHeight, bounds.height);
            }
            graphics.dispose();

            try (var bytes = new ByteArrayOutputStream()) {
                ImageIO.write(image.getSubimage(0, 0, atlasWidth, y + rowHeight + 2), "png", bytes);
                byte[] png = bytes.toByteArray();
                var pixmap = new Pixmap(png, 0, png.length);
                var texture = new Texture(pixmap);
                pixmap.dispose();
                texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                var font = new BitmapFont(data, new TextureRegion(texture), false);
                font.setOwnsTexture(true);
                data.setScale(1f / scale);
                return new Face(font);
            } catch (IOException error) {
                throw new IllegalStateException("Could not build the font atlas", error);
            }
        }
    }

    public final Face small = Face.create(13, Font.PLAIN);
    public final Face body = Face.create(16, Font.PLAIN);
    public final Face strong = Face.create(16, Font.BOLD);
    public final Face heading = Face.create(23, Font.BOLD);
    final ShapeRenderer shapes = new ShapeRenderer();
    final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout measure = new GlyphLayout();
    private final float height;

    Canvas(float height) {
        this.height = height;
    }

    void project(OrthographicCamera camera) {
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);
    }

    void rect(float x, float y, float width, float boxHeight, Color fill) {
        shapes.setColor(fill);
        shapes.rect(x, height - y - boxHeight, width, boxHeight);
    }

    void rounded(float x, float y, float width, float boxHeight, float radius, Color fill) {
        rect(x + radius, y, width - 2 * radius, boxHeight, fill);
        rect(x, y + radius, radius, boxHeight - 2 * radius, fill);
        rect(x + width - radius, y + radius, radius, boxHeight - 2 * radius, fill);
        circle(x + radius, y + radius, radius, fill);
        circle(x + width - radius, y + radius, radius, fill);
        circle(x + radius, y + boxHeight - radius, radius, fill);
        circle(x + width - radius, y + boxHeight - radius, radius, fill);
    }

    void circle(float x, float y, float radius, Color fill) {
        shapes.setColor(fill);
        shapes.circle(x, height - y, radius, 28);
    }

    void line(float x1, float y1, float x2, float y2, float width, Color color) {
        shapes.setColor(color);
        shapes.rectLine(x1, height - y1, x2, height - y2, width);
    }

    void triangle(float x1, float y1, float x2, float y2, float x3, float y3, Color color) {
        shapes.setColor(color);
        shapes.triangle(x1, height - y1, x2, height - y2, x3, height - y3);
    }

    void text(Face face, String value, float x, float y, Color color) {
        face.font.setColor(color);
        face.font.draw(batch, value, x, height - y);
    }

    void right(Face face, String value, float x, float y, Color color) {
        text(face, value, x - width(face, value), y, color);
    }

    void centered(Face face, String value, float x, float y, Color color) {
        text(face, value, x - width(face, value) / 2, y, color);
    }

    private float width(Face face, String value) {
        measure.setText(face.font, value);
        return measure.width;
    }

    static String number(double value, int decimals) {
        double normalized = Math.abs(value) < 0.5 * Math.pow(10, -decimals) ? 0 : value;
        return String.format(Locale.ROOT, "%." + decimals + "f", normalized)
                .replace('.', ',').replace('-', '−');
    }

    @Override
    public void dispose() {
        small.font.dispose();
        body.font.dispose();
        strong.font.dispose();
        heading.font.dispose();
        shapes.dispose();
        batch.dispose();
    }
}

package net.teamfruit.signpic.attr;

import org.joml.Quaternionf;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SignPictureMeta {
    private static final Pattern TIMELINE = Pattern.compile("\\((?:([^)]*?)~)?(.*?)\\)");
    private static final Pattern PROP = Pattern.compile("([^\\d\\-+Ee.]?)([\\d\\-+Ee.]*)");

    public float width = 1.0f;
    public float height = 1.0f;
    public boolean widthDefined;
    public boolean heightDefined;
    public float offsetX;
    public float offsetY;
    public float offsetZ;
    public float centerX;
    public float centerY;
    public float centerZ;
    public float rotationX;
    public float rotationY;
    public float rotationZ;
    public float axisAngle;
    public float axisX;
    public float axisY;
    public float axisZ;
    public float u;
    public float v;
    public float textureWidth = 1.0f;
    public float textureHeight = 1.0f;
    public float splitWidth = 1.0f;
    public float splitHeight = 1.0f;
    public float opacity = 1.0f;
    public boolean repeat = true;
    public boolean mipmap = true;
    public boolean lighting;
    public boolean invalid;
    public String source = "";

    private SignPictureMeta() {
    }

    public static SignPictureMeta parse(String source) {
        SignPictureMeta meta = new SignPictureMeta();
        if (source == null) {
            return meta;
        }
        meta.source = source;
        String base = TIMELINE.matcher(source).replaceAll("");
        meta.parseProps(base);
        Matcher timeline = TIMELINE.matcher(source);
        while (timeline.find()) {
            meta.parseProps(timeline.group(2));
        }
        if (!meta.widthDefined) {
            meta.width = Float.NaN;
        }
        if (!meta.heightDefined) {
            meta.height = Float.NaN;
        }
        return meta;
    }

    private void parseProps(String props) {
        Matcher matcher = PROP.matcher(props);
        while (matcher.find()) {
            String key = matcher.group(1);
            String rawValue = matcher.group(2);
            if ((key == null || key.isEmpty()) && (rawValue == null || rawValue.isEmpty())) {
                continue;
            }
            if (!parseProp(key == null ? "" : key, rawValue == null ? "" : rawValue)) {
                invalid = true;
            }
        }
    }

    private boolean parseProp(String key, String value) {
        return switch (key) {
            case "" -> {
                width = parseFloat(value, Float.NaN);
                widthDefined = !Float.isNaN(width);
                yield true;
            }
            case "x" -> {
                height = parseFloat(value, Float.NaN);
                heightDefined = !Float.isNaN(height);
                yield true;
            }
            case "L" -> {
                offsetX -= parseOffset(value);
                yield true;
            }
            case "R" -> {
                offsetX += parseOffset(value);
                yield true;
            }
            case "D" -> {
                offsetY -= parseOffset(value);
                yield true;
            }
            case "U" -> {
                offsetY += parseOffset(value);
                yield true;
            }
            case "B" -> {
                offsetZ -= parseOffset(value);
                yield true;
            }
            case "F" -> {
                offsetZ += parseOffset(value);
                yield true;
            }
            case "M" -> {
                centerX += parseFloat(value, 0.0f);
                yield true;
            }
            case "N" -> {
                centerY += parseFloat(value, 0.0f);
                yield true;
            }
            case "O" -> {
                centerZ += parseFloat(value, 0.0f);
                yield true;
            }
            case "X" -> {
                rotationX += parseRotationUnit(value);
                yield true;
            }
            case "Y" -> {
                rotationY += parseRotationUnit(value);
                yield true;
            }
            case "Z" -> {
                rotationZ += parseRotationUnit(value);
                yield true;
            }
            case "A" -> {
                axisAngle += parseFloat(value, 0.0f) * 45.0f;
                yield true;
            }
            case "I" -> {
                axisX += value.isEmpty() ? 1.0f : parseFloat(value, 1.0f);
                yield true;
            }
            case "J" -> {
                axisY += value.isEmpty() ? 1.0f : parseFloat(value, 1.0f);
                yield true;
            }
            case "K" -> {
                axisZ += value.isEmpty() ? 1.0f : parseFloat(value, 1.0f);
                yield true;
            }
            case "u" -> {
                u = parseFloat(value, 0.0f);
                yield true;
            }
            case "v" -> {
                v = parseFloat(value, 0.0f);
                yield true;
            }
            case "w" -> {
                textureWidth = parseFloat(value, 1.0f);
                yield true;
            }
            case "h" -> {
                textureHeight = parseFloat(value, 1.0f);
                yield true;
            }
            case "c" -> {
                splitWidth = parseFloat(value, 1.0f);
                yield true;
            }
            case "s" -> {
                splitHeight = parseFloat(value, 1.0f);
                yield true;
            }
            case "o" -> {
                opacity = Math.max(0.0f, Math.min(1.0f, parseFloat(value, 10.0f) / 10.0f));
                yield true;
            }
            case "r" -> {
                repeat = false;
                yield true;
            }
            case "m" -> {
                mipmap = false;
                yield true;
            }
            case "l" -> {
                lighting = true;
                yield true;
            }
            case "t", "k", "b", "d", "f", "g" -> true;
            default -> false;
        };
    }

    public Size resolveSize(int imageWidth, int imageHeight) {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return new Size(1.0f, 1.0f);
        }
        if (widthDefined && heightDefined) {
            return new Size(width, height);
        }
        if (widthDefined) {
            return new Size(width, width * imageHeight / imageWidth);
        }
        if (heightDefined) {
            return new Size(height * imageWidth / imageHeight, height);
        }
        return new Size((float) imageWidth / imageHeight, 1.0f);
    }

    public Quaternionf rotation() {
        Quaternionf quaternion = new Quaternionf();
        if (axisAngle != 0.0f && (axisX != 0.0f || axisY != 0.0f || axisZ != 0.0f)) {
            quaternion.rotateAxis((float) Math.toRadians(axisAngle), axisX, axisY, axisZ);
        }
        if (rotationX != 0.0f) {
            quaternion.rotateX((float) Math.toRadians(rotationX));
        }
        if (rotationY != 0.0f) {
            quaternion.rotateY((float) Math.toRadians(rotationY));
        }
        if (rotationZ != 0.0f) {
            quaternion.rotateZ((float) Math.toRadians(rotationZ));
        }
        return quaternion;
    }

    private static float parseOffset(String value) {
        return value.isEmpty() ? 0.5f : parseFloat(value, 0.0f);
    }

    private static float parseRotationUnit(String value) {
        return (value.isEmpty() ? 4.0f : parseFloat(value, 4.0f)) * 45.0f;
    }

    private static float parseFloat(String value, float fallback) {
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public record Size(float width, float height) {
    }
}

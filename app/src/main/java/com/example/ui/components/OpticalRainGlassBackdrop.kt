package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.opengl.GLUtils
import android.view.TextureView
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val VERTEX_SHADER_ES3 = """#version 300 es
in vec2 a_pos;
out vec2 v_uv;
void main() {
  v_uv = a_pos * 0.5 + 0.5;
  gl_Position = vec4(a_pos, 0.0, 1.0);
}
"""

private const val FRAGMENT_SHADER_ES3 = """#version 300 es
precision highp float;
in vec2 v_uv;
out vec4 fragColor;

uniform sampler2D u_tex;
uniform vec2 u_res;
uniform float u_time;
uniform float u_flash;

float safeSmoothstep(float a, float b, float x) {
  if (abs(a - b) < 1e-6) return step(a, x);
  float t = clamp((x - a) / (b - a), 0.0, 1.0);
  return t * t * (3.0 - 2.0 * t);
}

vec3 N13(float p) {
  vec3 p3 = fract(vec3(p) * vec3(0.1031, 0.11369, 0.13787));
  p3 += dot(p3, p3.yzx + 19.19);
  return fract(vec3((p3.x + p3.y) * p3.z, (p3.x + p3.z) * p3.y, (p3.y + p3.z) * p3.x));
}

float N(float t) {
  return fract(sin(t * 12345.564) * 7658.76);
}

float Saw(float b, float t) {
  return safeSmoothstep(0.0, b, t) * safeSmoothstep(1.0, b, t);
}

vec2 DropLayer2(vec2 uv, float t) {
  vec2 UV = uv;
  uv.y += t * 0.75;
  vec2 a = vec2(6.0, 1.0);
  vec2 grid = a * 2.0;
  vec2 id = floor(uv * grid);

  float colShift = N(id.x);
  uv.y += colShift;

  id = floor(uv * grid);
  vec3 n = N13(id.x * 35.2 + id.y * 2376.1);
  vec2 st = fract(uv * grid) - vec2(0.5, 0.0);

  float x = n.x - 0.5;
  float y = UV.y * 20.0;
  float wiggle = sin(y + sin(y));
  x += wiggle * (0.5 - abs(x)) * (n.z - 0.5);
  x *= 0.7;
  float ti = fract(t + n.z);
  y = (Saw(0.85, ti) - 0.5) * 0.9 + 0.5;
  vec2 p = vec2(x, y);

  float d = length((st - p) * a.yx);
  float mainDrop = safeSmoothstep(0.4, 0.0, d);

  float r = sqrt(safeSmoothstep(1.0, y, st.y));
  float cd = abs(st.x - x);
  float trail = safeSmoothstep(0.23 * r, 0.15 * r * r, cd);
  float trailFront = safeSmoothstep(-0.02, 0.02, st.y - y);
  trail *= trailFront * r * r;

  y = UV.y;
  float trail2 = safeSmoothstep(0.2 * r, 0.0, cd);
  float droplets = max(0.0, (sin(y * (1.0 - y) * 120.0) - st.y)) * trail2 * trailFront * n.z;
  y = fract(y * 10.0) + (st.y - 0.5);
  float dd = length(st - vec2(x, y));
  droplets = safeSmoothstep(0.3, 0.0, dd);
  float m = mainDrop + droplets * r * trailFront;

  return vec2(m, trail);
}

float StaticDrops(vec2 uv, float t) {
  uv *= 40.0;
  vec2 id = floor(uv);
  uv = fract(uv) - 0.5;
  vec3 n = N13(id.x * 107.45 + id.y * 3543.654);
  vec2 p = (n.xy - 0.5) * 0.7;
  float d = length(uv - p);
  float fade = Saw(0.025, fract(t + n.z));
  float c = safeSmoothstep(0.3, 0.0, d) * fract(n.z * 10.0) * fade;
  return c;
}

vec2 Drops(vec2 uv, float t, float l0, float l1, float l2) {
  float s = StaticDrops(uv, t) * l0;
  vec2 m1 = DropLayer2(uv, t) * l1;
  vec2 m2 = DropLayer2(uv * 1.85, t) * l2;
  float c = s + m1.x + m2.x;
  c = safeSmoothstep(0.3, 1.0, c);
  return vec2(c, max(m1.y * l0, m2.y * l1));
}

void main() {
  vec2 uv = (gl_FragCoord.xy - 0.5 * u_res) / u_res.y;
  vec2 UV = gl_FragCoord.xy / u_res;
  float t = u_time * 0.22;

  float staticDrops = 0.85;
  float layer1 = 0.9;
  float layer2 = 0.75;

  vec2 c = Drops(uv, t, staticDrops, layer1, layer2);
  vec2 e = vec2(0.001, 0.0);
  float cx = Drops(uv + e, t, staticDrops, layer1, layer2).x;
  float cy = Drops(uv + e.yx, t, staticDrops, layer1, layer2).x;
  vec2 n = vec2(cx - c.x, cy - c.x);

  float maxBlur = 4.5;
  float minBlur = 0.6;
  float focus = mix(maxBlur - c.y * maxBlur, minBlur, safeSmoothstep(0.1, 0.2, c.x));

  vec2 refractUv = UV + n * 1.35;
  vec3 col = vec3(0.0);
  float total = 0.0;
  for (float x = -2.0; x <= 2.0; x += 1.0) {
    for (float y = -2.0; y <= 2.0; y += 1.0) {
      vec2 offs = vec2(x, y) * focus * 0.0018;
      col += texture(u_tex, clamp(refractUv + offs, 0.002, 0.998)).rgb;
      total += 1.0;
    }
  }
  col /= total;

  float flashBoost = 1.0 + u_flash * 2.8;
  col *= flashBoost;
  col += vec3(0.16, 0.22, 0.32) * u_flash * (0.4 + c.x * 1.4);

  fragColor = vec4(col, 1.0);
}
"""

private data class LightGroup(
    val color: Int,
    val count: Int,
    val yMin: Float,
    val yMax: Float,
    val rMax: Float
)

private fun createRainBackdropBitmap(flipYForGl: Boolean): Bitmap {
    val size = 1024
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    if (flipYForGl) {
        canvas.save()
        canvas.translate(0f, size.toFloat())
        canvas.scale(1f, -1f)
    }

    val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            intArrayOf(
                AndroidColor.parseColor("#0b1018"),
                AndroidColor.parseColor("#182230"),
                AndroidColor.parseColor("#25303d"),
                AndroidColor.parseColor("#0c0f14"),
                AndroidColor.parseColor("#07090c")
            ),
            floatArrayOf(0.0f, 0.45f, 0.68f, 0.72f, 1.0f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), skyPaint)

    val buildingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#080b10")
        style = Paint.Style.FILL
    }
    var x = 0
    while (x < size) {
        val h = 120f + sin(x * 0.015f) * 65f + ((x * 37) % 90)
        canvas.drawRect(x.toFloat(), 730f - h, (x + 30).toFloat(), 730f + 300f, buildingPaint)
        x += 28
    }

    val lightGroups = listOf(
        LightGroup(AndroidColor.argb(230, 255, 185, 95), 55, 660f, 860f, 16f),
        LightGroup(AndroidColor.argb(217, 255, 65, 45), 24, 720f, 840f, 12f),
        LightGroup(AndroidColor.argb(217, 210, 230, 255), 35, 620f, 820f, 14f)
    )
    val rng = Random(System.nanoTime())
    val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (group in lightGroups) {
        val edgeColor = group.color and 0x00FFFFFF
        for (i in 0 until group.count) {
            val lx = rng.nextFloat() * 1024f
            val ly = group.yMin + rng.nextFloat() * (group.yMax - group.yMin)
            val lr = 4f + rng.nextFloat() * group.rMax
            bokehPaint.shader = RadialGradient(
                lx, ly, lr,
                group.color, edgeColor,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(lx, ly, lr, bokehPaint)
        }
    }

    if (flipYForGl) {
        canvas.restore()
    }
    return bitmap
}

private class RainGlassGlController {
    private val lock = Object()

    @Volatile private var running = false
    @Volatile private var paused = false
    @Volatile private var pendingSurface: SurfaceTexture? = null
    @Volatile private var width = 0
    @Volatile private var height = 0
    @Volatile private var sizeDirty = false

    private var renderThread: Thread? = null

    fun onSurfaceAvailable(surface: SurfaceTexture, w: Int, h: Int) {
        synchronized(lock) {
            pendingSurface = surface
            width = w
            height = h
            sizeDirty = true
            startThreadLocked()
        }
    }

    fun onSurfaceSizeChanged(w: Int, h: Int) {
        synchronized(lock) {
            width = w
            height = h
            sizeDirty = true
        }
    }

    fun onSurfaceDestroyed() {
        val threadToJoin: Thread?
        synchronized(lock) {
            running = false
            pendingSurface = null
            threadToJoin = renderThread
            renderThread = null
            (lock as Object).notifyAll()
        }
        try {
            threadToJoin?.join(500)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    fun setPaused(isPaused: Boolean) {
        synchronized(lock) {
            paused = isPaused
            (lock as Object).notifyAll()
        }
    }

    private fun startThreadLocked() {
        if (renderThread != null) return
        running = true
        val thread = Thread({ runGlLoop() }, "OpticalRainGlassGL")
        renderThread = thread
        thread.start()
    }

    private fun runGlLoop() {
        val surface = pendingSurface ?: return
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var context: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        var program = 0
        var vbo = 0
        var textureId = 0

        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] <= 0) {
                return
            }
            val config = configs[0] ?: return

            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 3,
                EGL14.EGL_NONE
            )
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
            if (context == EGL14.EGL_NO_CONTEXT) return

            eglSurface = EGL14.eglCreateWindowSurface(
                display, config, surface, intArrayOf(EGL14.EGL_NONE), 0
            )
            if (eglSurface == EGL14.EGL_NO_SURFACE) return
            if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)) return
            EGL14.eglSwapInterval(display, 1)

            val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER_ES3)
            val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_ES3)
            if (vs == 0 || fs == 0) return

            program = GLES30.glCreateProgram()
            GLES30.glAttachShader(program, vs)
            GLES30.glAttachShader(program, fs)
            GLES30.glLinkProgram(program)
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)

            val linkStatus = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) return
            GLES30.glUseProgram(program)

            val quad = floatArrayOf(
                -1f, -1f, 1f, -1f, -1f, 1f,
                -1f, 1f, 1f, -1f, 1f, 1f
            )
            val quadBuf = ByteBuffer.allocateDirect(quad.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(quad)
            quadBuf.position(0)

            val vbos = IntArray(1)
            GLES30.glGenBuffers(1, vbos, 0)
            vbo = vbos[0]
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, quadBuf, GLES30.GL_STATIC_DRAW)

            val posLoc = GLES30.glGetAttribLocation(program, "a_pos")
            GLES30.glEnableVertexAttribArray(posLoc)
            GLES30.glVertexAttribPointer(posLoc, 2, GLES30.GL_FLOAT, false, 0, 0)

            val textures = IntArray(1)
            GLES30.glGenTextures(1, textures, 0)
            textureId = textures[0]
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
            val backdropBitmap = createRainBackdropBitmap(flipYForGl = true)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, backdropBitmap, 0)
            backdropBitmap.recycle()
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

            val uTex = GLES30.glGetUniformLocation(program, "u_tex")
            val uRes = GLES30.glGetUniformLocation(program, "u_res")
            val uTime = GLES30.glGetUniformLocation(program, "u_time")
            val uFlash = GLES30.glGetUniformLocation(program, "u_flash")

            val startNanos = System.nanoTime()
            var prevT = 0f
            var flash = 0f
            var nextLightning = 0.70f
            val rng = Random(System.nanoTime())

            while (running) {
                synchronized(lock) {
                    while (running && paused) {
                        try {
                            (lock as Object).wait()
                        } catch (_: InterruptedException) {
                            return
                        }
                    }
                    if (!running) return@synchronized
                    if (sizeDirty && width > 0 && height > 0) {
                        GLES30.glViewport(0, 0, width, height)
                        sizeDirty = false
                    }
                }
                if (!running) break

                val w = width
                val h = height
                if (w <= 0 || h <= 0) continue

                val t = ((System.nanoTime() - startNanos) / 1_000_000_000.0).toFloat()
                val dt = (t - prevT).coerceIn(0f, 0.1f)
                prevT = t

                if (t >= nextLightning) {
                    flash = 0.98f
                    StormEventBus.emitLightning(flash)
                    nextLightning = t + if (rng.nextFloat() < 0.32f) 0.18f else (3.8f + rng.nextFloat() * 5.0f)
                }
                flash *= 0.88.pow((dt * 60.0).coerceAtLeast(1.0)).toFloat()
                StormEventBus.flashIntensity = maxOf(StormEventBus.flashIntensity, flash)

                GLES30.glUseProgram(program)
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
                GLES30.glUniform1i(uTex, 0)
                GLES30.glUniform2f(uRes, w.toFloat(), h.toFloat())
                GLES30.glUniform1f(uTime, t)
                GLES30.glUniform1f(uFlash, flash)

                GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
                EGL14.eglSwapBuffers(display, eglSurface)
            }
        } catch (_: Throwable) {
            // Static rain backdrop remains visible beneath if GLES3 is unavailable on host
        } finally {
            if (display != EGL14.EGL_NO_DISPLAY && context != EGL14.EGL_NO_CONTEXT && eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)
                if (textureId != 0) GLES30.glDeleteTextures(1, intArrayOf(textureId), 0)
                if (vbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
                if (program != 0) GLES30.glDeleteProgram(program)
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            }
            if (display != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(display, eglSurface)
            }
            if (display != EGL14.EGL_NO_DISPLAY && context != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(display, context)
            }
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglTerminate(display)
            }
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        if (shader == 0) return 0
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

@Composable
fun OpticalRainGlassBackdrop(modifier: Modifier = Modifier) {
    val isInspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { RainGlassGlController() }

    val fallbackLights = remember {
        val rng = Random(2026)
        buildList {
            repeat(55) {
                add(Triple(Offset(rng.nextFloat(), (660f + rng.nextFloat() * 200f) / 1024f), 4f + rng.nextFloat() * 16f, Color(0xE6FFB95F)))
            }
            repeat(24) {
                add(Triple(Offset(rng.nextFloat(), (720f + rng.nextFloat() * 120f) / 1024f), 4f + rng.nextFloat() * 12f, Color(0xD9FF412D)))
            }
            repeat(35) {
                add(Triple(Offset(rng.nextFloat(), (620f + rng.nextFloat() * 200f) / 1024f), 4f + rng.nextFloat() * 14f, Color(0xD9D2E6FF)))
            }
        }
    }

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> controller.setPaused(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.onSurfaceDestroyed()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05070A))
            .testTag("optical_rain_glass_backdrop")
    ) {
        // Static backdrop matching texture sky, skyline & bokeh lights (instant fallback before GL first frame)
        ComposeCanvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF0B1018),
                    0.45f to Color(0xFF182230),
                    0.68f to Color(0xFF25303D),
                    0.72f to Color(0xFF0C0F14),
                    1.0f to Color(0xFF07090C)
                )
            )
            val scaleX = w / 1024f
            val scaleY = h / 1024f
            var x = 0
            while (x < 1024) {
                val bh = 120f + sin(x * 0.015f) * 65f + ((x * 37) % 90)
                drawRect(
                    color = Color(0xFF080B10),
                    topLeft = Offset(x * scaleX, (730f - bh) * scaleY),
                    size = Size(30f * scaleX, (bh + 300f) * scaleY)
                )
                x += 28
            }
            for ((normPos, radius, lightColor) in fallbackLights) {
                val center = Offset(normPos.x * w, normPos.y * h)
                val r = radius * ((scaleX + scaleY) * 0.5f)
                if (r > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(lightColor, Color.Transparent),
                            center = center,
                            radius = r
                        ),
                        radius = r,
                        center = center
                    )
                }
            }
        }

        if (!isInspection) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = true
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                controller.onSurfaceAvailable(surface, width, height)
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                controller.onSurfaceSizeChanged(width, height)
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                controller.onSurfaceDestroyed()
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                }
            )
        }
    }
}

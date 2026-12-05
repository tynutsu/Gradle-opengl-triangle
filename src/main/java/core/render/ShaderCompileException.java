package core.render;

/**
 * A shader failed to compile or a program failed to link, in a named
 * backend and stage, with the driver's info log attached. The log is
 * the evidence: a compile failure is never reported as a bare
 * "shader failed" — the log names the line and the reason.
 */
public class ShaderCompileException extends RuntimeException {

    private final RenderBackend.BackendKind backend;
    private final RenderBackend.ShaderStage stage;
    private final String infoLog;

    public ShaderCompileException(RenderBackend.BackendKind backend,
                                  RenderBackend.ShaderStage stage,
                                  String infoLog) {
        super("[" + backend + " " + stage + "] shader compilation failed: " + infoLog);
        this.backend = backend;
        this.stage = stage;
        this.infoLog = infoLog;
    }

    public ShaderCompileException(RenderBackend.BackendKind backend,
                                  String what, String infoLog) {
        super("[" + backend + "] " + what + " failed: " + infoLog);
        this.backend = backend;
        this.stage = null;
        this.infoLog = infoLog;
    }

    public RenderBackend.BackendKind backend() {
        return backend;
    }

    /** Null for link failures, which are not one stage's fault. */
    public RenderBackend.ShaderStage stage() {
        return stage;
    }

    /** The driver info log, verbatim. */
    public String infoLog() {
        return infoLog;
    }
}

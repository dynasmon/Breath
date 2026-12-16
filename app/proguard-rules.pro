# ML Kit discovers this single registrar via manifest metadata and reflection.
-keep,allowoptimization class com.google.mlkit.common.internal.CommonComponentRegistrar {
    public <init>();
}

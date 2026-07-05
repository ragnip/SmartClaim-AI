{{/* Shared labels applied to every resource this chart renders. */}}
{{- define "smartclaim.labels" -}}
app.kubernetes.io/part-of: smartclaim
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version }}
{{- end -}}

{{/* Resolves a service's image: <imageRegistry>/smartclaim-<image>:<tag> if imageRegistry is
    set, otherwise smartclaim-ai-platform-<image>:<tag> (matching `docker compose build`'s
    default local tags), so the chart works against local images with zero config. */}}
{{- define "smartclaim.image" -}}
{{- if .root.Values.global.imageRegistry -}}
{{ .root.Values.global.imageRegistry }}/smartclaim-{{ .svc.image }}:{{ .root.Values.global.imageTag }}
{{- else -}}
smartclaim-ai-platform-{{ .svc.image }}:{{ .root.Values.global.imageTag }}
{{- end -}}
{{- end -}}

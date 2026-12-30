{{/* Nom complet des ressources : <release>-nida-i, ou <release> s'il contient déjà le nom du chart */}}
{{- define "nida-i.fullname" -}}
{{- if contains .Chart.Name .Release.Name -}}
{{- .Release.Name | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- printf "%s-%s" .Release.Name .Chart.Name | trunc 63 | trimSuffix "-" -}}
{{- end -}}
{{- end -}}

{{- define "nida-i.selectorLabels" -}}
app.kubernetes.io/name: {{ .Chart.Name }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}

{{- define "nida-i.labels" -}}
{{ include "nida-i.selectorLabels" . }}
app.kubernetes.io/version: {{ .Values.image.tag | default .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" }}
{{- end -}}

{{- define "nida-i.image" -}}
{{- printf "%s:%s" .Values.image.repository (.Values.image.tag | default .Chart.AppVersion) -}}
{{- end -}}

{{/* Postgres embarqué (postgresql.enabled) */}}
{{- define "nida-i.postgresql.fullname" -}}
{{- printf "%s-postgresql" (include "nida-i.fullname" .) | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "nida-i.postgresql.selectorLabels" -}}
app.kubernetes.io/name: {{ .Chart.Name }}-postgresql
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}

{{- define "nida-i.postgresql.image" -}}
{{- printf "%s:%s" .Values.postgresql.image.repository .Values.postgresql.image.tag -}}
{{- end -}}

{{/* Échoue au rendu si la base est activée sans ses identifiants */}}
{{- define "nida-i.postgresql.checkCredentials" -}}
{{- if .Values.postgresql.enabled -}}
{{- $_ := required "postgresql.enabled exige secretEnv.DB_USERNAME" .Values.secretEnv.DB_USERNAME -}}
{{- $_ := required "postgresql.enabled exige secretEnv.DB_PASSWORD" .Values.secretEnv.DB_PASSWORD -}}
{{- end -}}
{{- end -}}

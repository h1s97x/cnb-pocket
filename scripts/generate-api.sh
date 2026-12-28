#!/usr/bin/env bash
set -euo pipefail
# 以 CNB OpenAPI 为单一契约源生成传输层；仅使用 apis/models/CollectionFormats，
# 认证、错误翻译、缓存等业务语义保留在 core/net 手写层。
GEN_VERSION=7.29.0
NPM_CLI_VERSION=2.27.0
OUT=app/src/main/java/dev/h1s97x/cnbpocket/api/generated
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

curl -fsSL https://api.cnb.cool/swagger.json -o "$TMP/swagger.json"
mkdir -p "$TMP/out"
cat > "$TMP/out/.openapi-generator-ignore" <<'IGNORE'
**/infrastructure/**
!**/infrastructure/CollectionFormats.kt
**/auth/**
IGNORE

npx -y "@openapitools/openapi-generator-cli@${NPM_CLI_VERSION}" version-manager set "${GEN_VERSION}"
npx -y "@openapitools/openapi-generator-cli@${NPM_CLI_VERSION}" generate \
  -i "$TMP/swagger.json" -g kotlin --library jvm-retrofit2 \
  -o "$TMP/out" --skip-validate-spec \
  --global-property=apiTests=false,modelTests=false,apiDocs=false,modelDocs=false \
  --additional-properties=serializationLibrary=kotlinx_serialization,useCoroutines=true,useResponseAsReturnType=false,sourceFolder=.,packageName=dev.h1s97x.cnbpocket.api.generated

rm -rf "$OUT/apis" "$OUT/models" "$OUT/infrastructure"
mkdir -p "$OUT"
cp -R "$TMP/out/dev/h1s97x/cnbpocket/api/generated/apis" "$OUT/apis"
cp -R "$TMP/out/dev/h1s97x/cnbpocket/api/generated/models" "$OUT/models"
cp -R "$TMP/out/dev/h1s97x/cnbpocket/api/generated/infrastructure" "$OUT/infrastructure"

# Kotlin 的 Enum.name 与名为 name 的枚举项冲突，改为 Name（序列化值不变）
python3 - "$OUT/apis" <<'PY'
import os, sys
for fn in os.listdir(sys.argv[1]):
    p = os.path.join(sys.argv[1], fn)
    s = open(p, encoding='utf-8').read()
    old = '@SerialName(value = "name") name("name")'
    if old in s:
        open(p, 'w', encoding='utf-8').write(s.replace(old, '@SerialName(value = "name") Name("name")'))
PY

# 生成器把无结构的 Any 字段标为 @Contextual Any，kotlinx.serialization 无内置 Any 序列化器；
# 统一替换为 JsonElement，保留原始 JSON 结构且可编译。
python3 - "$OUT/models" <<'PY'
import os, sys
for fn in os.listdir(sys.argv[1]):
    p = os.path.join(sys.argv[1], fn)
    s = open(p, encoding='utf-8').read()
    if 'kotlin.Any' not in s:
        continue
    lines = s.splitlines()
    out = []
    for l in lines:
        if 'fun encode(' in l or 'fun decode(' in l:
            out.append(l)
            continue
        if 'kotlin.Any' in l:
            if out and '@Contextual @SerialName' in out[-1]:
                out[-1] = out[-1].replace('@Contextual ', '')
            l = l.replace('@Contextual ', '').replace('kotlin.Any', 'JsonElement')
        out.append(l)
    s = '\n'.join(out) + '\n'
    if 'JsonElement' in s and 'import kotlinx.serialization.json.JsonElement' not in s:
        s = s.replace('import kotlinx.serialization.Serializable\n',
                      'import kotlinx.serialization.Serializable\nimport kotlinx.serialization.json.JsonElement\n', 1)
    open(p, 'w', encoding='utf-8').write(s)
PY

# CNB 的 {repo} 本身含 `/`，需保留原始斜杠，不能让 Retrofit 默认编码
python3 - "$OUT/apis" <<'PY'
import os, sys
for fn in os.listdir(sys.argv[1]):
    p = os.path.join(sys.argv[1], fn)
    s = open(p, encoding='utf-8').read()
    if '@Path("repo") repo:' in s:
        open(p, 'w', encoding='utf-8').write(s.replace('@Path("repo") repo:', '@Path("repo", encoded = true) repo:'))
PY

echo "generated: $(find "$OUT" -name '*.kt' | wc -l) files"

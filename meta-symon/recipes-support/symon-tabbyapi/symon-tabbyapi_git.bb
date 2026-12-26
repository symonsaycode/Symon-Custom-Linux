SUMMARY = "The language model server: TabbyAPI with ExLlamaV3"
DESCRIPTION = "Answers chat requests on port 5000, in the format of OpenAI's \
API. Models, keys, logs and caches live on /data."
HOMEPAGE = "https://github.com/theroyallab/tabbyAPI"

# BSD-3-Clause and MIT are for the scripts of its web page, which is turned off.
LICENSE = "AGPL-3.0-only AND BSD-3-Clause AND MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=4ae09d45eac4aa08d013b5f2e01c67f6 \
                    file://endpoints/ui/static/vendor/highlight.js/LICENSE.txt;md5=1536cfb4c71fcc69423296231a64c1c4 \
                    file://endpoints/ui/static/vendor/katex/LICENSE.txt;md5=aa356cc4a1df93251b78a56725761e3f \
                    file://endpoints/ui/static/vendor/markdown-it.LICENSE.txt;md5=1f4bef649c471f79faf07cc69424de35"

SRC_URI = "git://github.com/symoneural/symon-tabbyAPI.git;protocol=https;branch=main \
           file://preset.yml \
           file://symon-tabbyapi.conf \
           file://symon-tabbyapi.service"
SRCREV = "29d9c46a5b7d7fdc98ba4947ecbc961a7c14c212"
PV = "0.0.1+git"

inherit systemd useradd

# Name, model folder, context, bits of the KV cache, and how it drafts ahead.
SYMON_PRESETS = " \
    smart|Qwen3.8-27B-exl3@SCP_3.00bpw|65536|8|mtp \
    long|Qwen3.5-9B-exl3@6.00bpw|262144|8|ngram \
    sharp|Qwen3.8-27B-exl3@SCP_4.00bpw|24576|6|mtp \
    small|Qwen3-8B-exl3@4.0bpw|32768|8|ngram \
"

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    app=${D}${datadir}/symon-tabbyapi
    install -d $app/presets
    cp -R --no-preserve=ownership ${S}/main.py ${S}/backends ${S}/common \
        ${S}/endpoints ${S}/sampler_overrides ${S}/templates $app

    for preset in ${@' '.join("'%s'" % p for p in d.getVar('SYMON_PRESETS').split())}; do
        echo "$preset" | while IFS='|' read -r name model context bits draft; do
            sed -e "s/@NAME@/$name/" -e "s/@MODEL@/$model/" -e "s/@CONTEXT@/$context/" \
                -e "s/@BITS@/$bits/g" -e "s/@DRAFT@/$draft/" ${UNPACKDIR}/preset.yml > $app/presets/$name.yml
        done
    done

    install -D -m 0644 ${UNPACKDIR}/symon-tabbyapi.service ${D}${systemd_system_unitdir}/symon-tabbyapi.service
    install -D -m 0644 ${UNPACKDIR}/symon-tabbyapi.conf ${D}${nonarch_libdir}/tmpfiles.d/symon-tabbyapi.conf
    sed -i -e 's,@bindir@,${bindir},' -e 's,@datadir@,${datadir},' -e 's,@libdir@,${libdir},' \
        ${D}${systemd_system_unitdir}/symon-tabbyapi.service ${D}${nonarch_libdir}/tmpfiles.d/symon-tabbyapi.conf
}

SYSTEMD_SERVICE:${PN} = "symon-tabbyapi.service"

# The number is fixed because the files on /data stay when the image is replaced.
USERADD_PACKAGES = "${PN}"
GROUPADD_PARAM:${PN} = "--system --gid 500 tabbyapi"
USERADD_PARAM:${PN} = "--system --uid 500 --gid tabbyapi --home-dir /data/tabbyapi \
                       --no-create-home --shell /sbin/nologin tabbyapi"

FILES:${PN} += "${nonarch_libdir}/tmpfiles.d"

RDEPENDS:${PN} = " \
    python3-aiofiles python3-aiohttp python3-async-lru python3-exllamav3 \
    python3-fastapi python3-httptools python3-huggingface-hub python3-jinja2 \
    python3-loguru python3-modules python3-numpy python3-packaging python3-pillow \
    python3-psutil python3-pydantic python3-rich python3-ruamel-yaml \
    python3-sse-starlette python3-tokenizers python3-uvicorn python3-uvloop \
"

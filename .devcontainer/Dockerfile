FROM mcr.microsoft.com/devcontainers/base:1-bookworm

ARG ANDROID_COMMAND_LINE_TOOLS_VERSION=13114758
ARG GRADLE_VERSION=8.13
ARG JADX_VERSION=1.5.2
ARG ACTIONLINT_VERSION=1.7.12
ARG ACTIONLINT_SHA256=8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8
ARG INSTALL_ANDROID_EMULATOR=false

ENV ANDROID_HOME=/opt/android-sdk \
    ANDROID_SDK_ROOT=/opt/android-sdk \
    JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
ENV PATH="${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/emulator:/opt/gradle/bin:/opt/jadx/bin:${PATH}"

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        aapt \
        apktool \
        ca-certificates \
        curl \
        openjdk-17-jdk-headless \
        unzip \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p "${ANDROID_HOME}/cmdline-tools" /opt/gradle /opt/jadx \
    && curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-${ANDROID_COMMAND_LINE_TOOLS_VERSION}_latest.zip" -o /tmp/android-tools.zip \
    && unzip -q /tmp/android-tools.zip -d "${ANDROID_HOME}/cmdline-tools" \
    && mv "${ANDROID_HOME}/cmdline-tools/cmdline-tools" "${ANDROID_HOME}/cmdline-tools/latest" \
    && rm /tmp/android-tools.zip \
    && yes | sdkmanager --licenses > /dev/null \
    && sdkmanager "platform-tools" "platforms;android-36" "build-tools;35.0.0" "build-tools;36.0.0" \
    && chown -R vscode:vscode "${ANDROID_HOME}"

RUN if [ "${INSTALL_ANDROID_EMULATOR}" = "true" ]; then \
        apt-get update \
        && apt-get install -y --no-install-recommends \
            libasound2 libgl1 libice6 libnss3 libpulse0 libsm6 libx11-6 libxcb1 libxcb-cursor0 libxcb-xinerama0 \
            libxcursor1 libxi6 libxkbcommon-x11-0 libxkbfile1 libxrandr2 libxrender1 libxss1 libxtst6 \
        && rm -rf /var/lib/apt/lists/* \
        && sdkmanager "emulator" "system-images;android-26;google_apis;x86_64" \
        && chown -R vscode:vscode "${ANDROID_HOME}"; \
    fi

RUN curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o /tmp/gradle.zip \
    && unzip -q /tmp/gradle.zip -d /opt/gradle \
    && mv "/opt/gradle/gradle-${GRADLE_VERSION}"/* /opt/gradle/ \
    && rmdir "/opt/gradle/gradle-${GRADLE_VERSION}" \
    && rm /tmp/gradle.zip \
    && curl -fsSL "https://github.com/skylot/jadx/releases/download/v${JADX_VERSION}/jadx-${JADX_VERSION}.zip" -o /tmp/jadx.zip \
    && unzip -q /tmp/jadx.zip -d /opt/jadx \
    && chmod +x /opt/jadx/bin/jadx /opt/jadx/bin/jadx-gui \
    && rm /tmp/jadx.zip

RUN curl -fsSL "https://github.com/rhysd/actionlint/releases/download/v${ACTIONLINT_VERSION}/actionlint_${ACTIONLINT_VERSION}_linux_amd64.tar.gz" -o /tmp/actionlint.tar.gz \
    && echo "${ACTIONLINT_SHA256}  /tmp/actionlint.tar.gz" | sha256sum -c - \
    && tar -xzf /tmp/actionlint.tar.gz -C /usr/local/bin actionlint \
    && rm /tmp/actionlint.tar.gz

#!/bin/sh
#
# Gradle start up script for UN*X
#

# Attempt to set APP_HOME
# Resolve links: $0 may be a link
PRG="$0"
# Need this for relative symlinks.
while [ -h "$PRG" ] ; do
    ls=`ls -ld "$PRG"`
    link=`expr "$ls" : '.*-> \(.*\)$'`
    if expr "$link" : '/.*' > /dev/null; then
        PRG="$link"
    else
        PRG=`dirname "$PRG"`"/$link"
    fi
done
SAVED="`pwd`"
cd "`dirname \"$PRG\"`" >/dev/null
APP_HOME="`pwd -P`"
cd "$SAVED" >/dev/null

APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`

# Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'

# Use the maximum available, or set MAX_FD != -1 to use that value.
MAX_FD="maximum"

warn () {
    echo "$*"
}

die () {
    echo
    echo "$*"
    echo
    exit 1
}

# OS specific support (must be 'true' or 'false').
cygwin=false
msys=false
darwin=false
nonstop=false
case "`uname`" in
  CYGWIN* )
    cygwin=true
    ;;
  Darwin* )
    darwin=true
    ;;
  MSYS* | MINGW* )
    msys=true
    ;;
  NONSTOP* )
    nonstop=true
    ;;
esac

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

# Determine the Java command to use to start the JVM.
if [ -n "$JAVA_HOME" ] ; then
    if [ -x "$JAVA_HOME/jre/sh/java" ] ; then
        JAVACMD="$JAVA_HOME/jre/sh/java"
    else
        JAVACMD="$JAVA_HOME/bin/java"
    fi
    if [ ! -x "$JAVACMD" ] ; then
        die "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME\n\nPlease set the JAVA_HOME variable in your environment to match the location of your Java installation."
    fi
else
    JAVACMD="java"
    which java >/dev/null 2>&1 || die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.\n\nPlease set the JAVA_HOME variable in your environment to match the location of your Java installation."
fi

# Increase the maximum file descriptors if we can.
if [ "$cygwin" = "false" -a "$darwin" = "false" -a "$nonstop" = "false" ] ; then
    MAX_FD_LIMIT=`ulimit -H -n`
    if [ $? -eq 0 ] ; then
        if [ "$MAX_FD" = "maximum" -o "$MAX_FD" = "max" ] ; then
            MAX_FD="$MAX_FD_LIMIT"
        fi
    fi
    if [ $? -ne 0 ] ; then
        warn "Could not query maximum file descriptor limit"
    fi
fi

# For Darwin, add options to specify how the application appears in the dock
if [ "$darwin" = "true" ] ; then
    DEFAULT_JVM_OPTS="$DEFAULT_JVM_OPTS \"-Xdock:name=$APP_NAME\" \"-Xdock:icon=$APP_HOME/media/gradle.icns\""
fi

# For Cygwin or MSYS, switch paths to Windows format before running java
if [ "$cygwin" = "true" -o "$msys" = "true" ] ; then
    APP_HOME=`cygpath --path --mixed "$APP_HOME"`
    CLASSPATH=`cygpath --path --mixed "$CLASSPATH"`
    JAVACMD=`cygpath --unix "$JAVACMD"`
    # We also need to handle the case where JAVA_HOME is set to a path with spaces.
    if [ -n "$JAVA_HOME" ] ; then
        JAVA_HOME=`cygpath --path --mixed "$JAVA_HOME"`
    fi
fi

# Escape application args
save () {
    for i do printf %s\\n "$i" | sed -e "s/'/'\\\\''/g" -e "s/\\\\/\\\\\\\\/g" ; done | tr '\n' ' '
}

# Collect all arguments for the java command, stacking them in the order they must be passed to the JVM.
# The order is:
# 1. JAVA_OPTS
# 2. DEFAULT_JVM_OPTS
# 3. GRADLE_OPTS
# 4. -classpath CLASSPATH
# 5. -Dgradle.app.name=APP_BASE_NAME
# 6. -Dgradle.app.version=VERSION
# 7. org.gradle.wrapper.GradleWrapperMain
# 8. @ARGV (the arguments to the wrapper)

JVM_OPTS=()

# Add JAVA_OPTS
if [ -n "$JAVA_OPTS" ] ; then
    IFS=' ' read -r -a JAVA_OPTS_ARRAY <<< "$JAVA_OPTS"
    JVM_OPTS+=("${JAVA_OPTS_ARRAY[@]}")
fi

# Add DEFAULT_JVM_OPTS
if [ -n "$DEFAULT_JVM_OPTS" ] ; then
    IFS=' ' read -r -a DEFAULT_JVM_OPTS_ARRAY <<< "$DEFAULT_JVM_OPTS"
    JVM_OPTS+=("${DEFAULT_JVM_OPTS_ARRAY[@]}")
fi

# Add GRADLE_OPTS
if [ -n "$GRADLE_OPTS" ] ; then
    IFS=' ' read -r -a GRADLE_OPTS_ARRAY <<< "$GRADLE_OPTS"
    JVM_OPTS+=("${GRADLE_OPTS_ARRAY[@]}")
fi

# Add -classpath
JVM_OPTS+=("-classpath" "$CLASSPATH")

# Add -Dgradle.app.name
JVM_OPTS+=("-Dgradle.app.name=$APP_BASE_NAME")

# Add -Dgradle.app.version
JVM_OPTS+=("-Dgradle.app.version=8.11.1")

# Add the main class
JVM_OPTS+=("org.gradle.wrapper.GradleWrapperMain")

# Add @ARGV
JVM_OPTS+=("$@")

# Execute the JVM
eval set -- "${JVM_OPTS[@]}"
exec "$JAVACMD" "$@"

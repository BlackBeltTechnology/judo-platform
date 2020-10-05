# RDBMS Db Host
# $env:JUDO_RDBMS_DIALECT=localhost

# RDBMS Db Port
# $env:JUDO_PLATFORM_RDBMS_DB_PORT=

# RDBMS Database name
# $env:JUDO_PLATFORM_RDBMS_DB_DATABASE=judo

# RDBMS XA supported  - true, false)
# $env:JUDO_PLATFORM_RDBMS_DB_XA=false

# RDBMS Connection pooler - hikari, dbcp2, transx
# $env:JUDO_PLATFORM_RDBMS_DB_POOL=hikari


$VERSION_NUMBER="2.0.1-SNAPSHOT"
$CURR_DIR=Get-Location

$KARAF_DIR="$CURR_DIR/.karaf"
New-Item -ItemType "directory" -Force $KARAF_DIR 
New-Item -ItemType "directory" -Force $KARAF_DIR/etc
New-Item -ItemType "directory" -Force $KARAF_DIR/deploy

Copy-Item -Force -Recurse $CURR_DIR/judo-platform-karaf-offline/target/assembly/etc/ $CURR_DIR/.karaf/

$RUN_DIR=".karaf-run"
Remove-Item -Recurse -Force -Path $RUN_DIR
New-Item -ItemType "directory" $RUN_DIR

tar xzf $CURR_DIR/judo-platform-karaf-offline/target/judo-platform-karaf-offline-$VERSION_NUMBER.tar.gz -C $RUN_DIR

$env:EXTRA_JAVA_OPTS="-Xmx512m -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8" 
$env:KARAF_BASE=$KARAF_DIR

Start-Process -NoNewWindow -Wait -FilePath $RUN_DIR\judo-platform-karaf-offline-$VERSION_NUMBER\bin\karaf.bat -ArgumentList run,clean,debug

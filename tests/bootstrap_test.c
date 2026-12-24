#include <errno.h>
#include <fcntl.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

static const char *prefs_xml;
static int test_open(const char *path, int flags, ...);

#define open test_open
#define main bootstrap_main
#include "../app/src/main/jniLibs/bootstrap.c"
#undef main
#undef open

/* Supply preferences through a pipe without opening any device paths. */
static int test_open(const char *path, int flags, ...)
{
    (void)flags;
    if (strcmp(path, PREFS_PATH) || !prefs_xml) {
        errno = ENOENT;
        return -1;
    }
    int fds[2];
    if (pipe(fds)) return -1;
    size_t len = strlen(prefs_xml);
    ssize_t written = write(fds[1], prefs_xml, len);
    close(fds[1]);
    if (written != (ssize_t)len) {
        close(fds[0]);
        return -1;
    }
    return fds[0];
}

static int check_prefs(const char *entries, int want_ro, int want_soft, int want_mods)
{
    char xml[1024], manager[256];
    snprintf(xml, sizeof(xml), "<map><string name=\"su_manager\">org.example.manager</string>%s</map>",
             entries);
    prefs_xml = xml;
    int soft = -1, mods = -1, ro = -1;
    int rc = read_prefs(manager, sizeof(manager), &soft, &mods, &ro);
    prefs_xml = NULL;
    if (rc || strcmp(manager, "org.example.manager") ||
        soft != want_soft || mods != want_mods || ro != want_ro) {
        printf("FAIL preferences: rc=%d ro=%d soft=%d mods=%d; entries=%s\n",
               rc, ro, soft, mods, entries);
        return 1;
    }
    return 0;
}

int main(void)
{
    int fails = 0;
    fails += check_prefs("", 1, 0, 0);
    fails += check_prefs("<boolean name=\"partitions_read_only\" value=\"true\" />", 1, 0, 0);
    fails += check_prefs("<boolean name=\"partitions_read_only\" value=\"false\" />", 0, 0, 0);
    fails += check_prefs("<boolean name=\"partitions_read_only\" value=\"invalid\" />", 1, 0, 0);
    fails += check_prefs("<boolean name=\"partitions_read_only\" />"
                         "<boolean name=\"soft_reboot\" value=\"true\" />", 1, 1, 0);
    fails += check_prefs("<boolean name=\"partitions_read_only\" value=\"false\" />"
                         "<boolean name=\"soft_reboot\" value=\"true\" />"
                         "<boolean name=\"disable_modules\" value=\"true\" />", 0, 1, 1);
    fails += check_prefs("<boolean name=\"soft_reboot\" value=\"true\" />"
                         "<boolean name=\"partitions_read_only\" value=\"false\" />", 0, 1, 0);

    static const struct { const char *name; int want; } partitions[] = {
        { "super", 1 }, { "misc", 1 }, { "steady", 0 },
        { "boot_a", 1 }, { "boot_b", 1 },
        { "system_a", 1 }, { "system_b", 1 }, { "steady_a", 1 },
        { "userdata", 0 }, { "metadata", 0 }, { "super_backup", 0 },
        { "boot_c", 0 }, { "a", 0 }, { "", 0 },
    };
    for (size_t i = 0; i < sizeof(partitions) / sizeof(partitions[0]); i++) {
        int got = should_ro(partitions[i].name);
        if (got != partitions[i].want) {
            printf("FAIL partition %s: got=%d want=%d\n",
                   partitions[i].name, got, partitions[i].want);
            fails++;
        }
    }
    printf("bootstrap preferences and partition rules: %s\n", fails ? "FAIL" : "PASS");
    return fails ? 1 : 0;
}

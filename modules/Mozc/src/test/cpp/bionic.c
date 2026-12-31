#define _GNU_SOURCE
#include <errno.h>
#include <stdarg.h>
#include <stddef.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

int *__errno(void) { return __errno_location(); }

enum { BIONIC_FILE_SIZE = 152 };

char __sF[3 * BIONIC_FILE_SIZE];

static FILE *host_stream(FILE *stream) {
    ptrdiff_t offset = (char *)stream - __sF;
    if (offset < 0 || offset >= (ptrdiff_t)sizeof(__sF)) return stream;
    FILE *streams[] = {stdin, stdout, stderr};
    return streams[offset / BIONIC_FILE_SIZE];
}

int bionic_fflush(FILE *stream) { return fflush(host_stream(stream)); }

int bionic_fputc(int character, FILE *stream) { return fputc(character, host_stream(stream)); }

size_t bionic_fwrite(const void *data, size_t size, size_t count, FILE *stream) {
    return fwrite(data, size, count, host_stream(stream));
}

int bionic_vfprintf(FILE *stream, const char *format, va_list arguments) {
    return vfprintf(host_stream(stream), format, arguments);
}

int bionic_fprintf(FILE *stream, const char *format, ...) {
    va_list arguments;
    va_start(arguments, format);
    int written = vfprintf(host_stream(stream), format, arguments);
    va_end(arguments);
    return written;
}

int __system_property_get(const char *name, char *value) {
    value[0] = '\0';
    return 0;
}

void android_set_abort_message(const char *message) { fprintf(stderr, "%s\n", message); }

int __android_log_write(int priority, const char *tag, const char *text) {
    return fprintf(stderr, "%s: %s\n", tag, text);
}

int __android_log_print(int priority, const char *tag, const char *format, ...) {
    va_list arguments;
    va_start(arguments, format);
    fprintf(stderr, "%s: ", tag);
    int written = vfprintf(stderr, format, arguments);
    va_end(arguments);
    fputc('\n', stderr);
    return written;
}

char *__gnu_strerror_r(int error, char *buffer, size_t length) { return strerror_r(error, buffer, length); }

long bionic_sysconf(int name) {
    switch (name) {
        case 0x27:
        case 0x28:
            return sysconf(_SC_PAGESIZE);
        case 0x60:
        case 0x61:
            return sysconf(_SC_NPROCESSORS_ONLN);
        case 0x46:
        case 0x47:
            return sysconf(_SC_GETPW_R_SIZE_MAX);
        default:
            return -1;
    }
}

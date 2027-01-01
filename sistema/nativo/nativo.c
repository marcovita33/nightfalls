/* Il legame fra Nightfalls e il nucleo Linux: schermo, tocco, tasti, file, suono, GPS.
   Questo e' il processo 1. Prima di Java monta i dischi e si sdoppia: il padre riaccende Nightfalls se si ferma. */
#define _GNU_SOURCE
#include "nativo.h"
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <linux/fb.h>
#include <linux/input.h>
#include <linux/soundcard.h>
#include <math.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/mman.h>
#include <sys/mount.h>
#include <sys/reboot.h>
#include <sys/stat.h>
#include <sys/wait.h>
#include <termios.h>
#include <time.h>
#include <ucontext.h>
#include <unistd.h>
#include <wchar.h>
#define STB_IMAGE_IMPLEMENTATION
#define STBI_ONLY_PNG
#define STBI_ONLY_JPEG
#define STBI_NO_STDIO
#define STBI_MAX_DIMENSIONS 8192
#include "stb_image.h"

static uint8_t *fb; static struct fb_var_screeninfo fv; static struct fb_fix_screeninfo ff; static uint32_t *prima; static int LW = 360, LH = 640;

void nf_diario(void *s) { dprintf(2, "[nightfalls] %s\n", (char *)s); }

/* Le lettere che Java scrive sul diario, una riga alla volta. */
wint_t nf_lettera(wchar_t c) {
    static char b[256]; static int n;
    if (c < 0x80) b[n++] = c;
    else if (c < 0x800) { b[n++] = 0xc0 | c >> 6; b[n++] = 0x80 | (c & 63); }
    else { b[n++] = 0xe0 | (c >> 12 & 15); b[n++] = 0x80 | (c >> 6 & 63); b[n++] = 0x80 | (c & 63); }
    if (c == '\n' || n > 250) { if (write(2, b, n) < 0) {} n = 0; }
    return c;
}

static void schermo(void) {
    int f = open("/dev/fb0", O_RDWR | O_CLOEXEC);
    if (f < 0 || ioctl(f, FBIOGET_VSCREENINFO, &fv) || ioctl(f, FBIOGET_FSCREENINFO, &ff)) { nf_diario("manca lo schermo"); return; }
    /* Senza la console di testo nessuno accende lo schermo: lo facciamo noi. */
    fv.activate = FB_ACTIVATE_NOW | FB_ACTIVATE_FORCE; ioctl(f, FBIOPUT_VSCREENINFO, &fv); ioctl(f, FBIOBLANK, FB_BLANK_UNBLANK);
    LW = fv.xres; LH = fv.yres;
    fb = mmap(0, ff.line_length * LH, PROT_READ | PROT_WRITE, MAP_SHARED, f, 0);
    if (fb == MAP_FAILED) fb = 0;
    prima = calloc(LW * LH, 4);
}
static void riga(int y, const uint32_t *p) {
    uint8_t *d = fb + y * ff.line_length;
    if (fv.bits_per_pixel == 32) memcpy(d, p, LW * 4);
    else for (int x = 0; x < LW; x++) ((uint16_t *)d)[x] = (p[x] >> 8 & 0xf800) | (p[x] >> 5 & 0x7e0) | (p[x] >> 3 & 0x1f);
}
/* Si riscrivono solo le righe cambiate: sul telefono il collegamento con lo schermo e' lento. */
void nf_mostra(void *q, int32_t w, int32_t h) {
    const uint32_t *p = q;
    if (!fb || w != LW || h != LH) return;
    for (int y = 0; y < h; y++, p += w) if (memcmp(prima + y * w, p, w * 4)) { memcpy(prima + y * w, p, w * 4); riga(y, p); }
}
int32_t nf_largo(void) { return LW; }
int32_t nf_alto(void) { return LH; }

static void logo(void) {
    int f = open("/dati/logo.png", O_RDONLY | O_CLOEXEC), w, h, c; struct stat s;
    if (f < 0) return;
    if (fb && !fstat(f, &s)) {
        uint8_t *b = malloc(s.st_size), *i = 0; uint32_t *p = calloc(LW * LH, 4);
        if (b && p && read(f, b, s.st_size) == s.st_size) i = stbi_load_from_memory(b, s.st_size, &w, &h, &c, 4);
        if (i && w <= LW && h <= LH) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            uint8_t *q = i + (y * w + x) * 4; p[((LH - h) / 2 + y) * LW + (LW - w) / 2 + x] = (q[0] * q[3] / 255) << 16 | (q[1] * q[3] / 255) << 8 | q[2] * q[3] / 255;
        }
        if (p) nf_mostra(p, LW, LH);
        free(b); free(p); free(i);
    }
    close(f);
}

/* ---- tocco e tasti */
#define MAX 8
static int ev[MAX], nev, minx, maxx, miny, maxy, px, py, giu, era, mosso, coda[64][3], c0, c1;
static void metti(int t, int x, int y) { int n = (c1 + 1) % 64; if (n == c0) return; coda[c1][0] = t; coda[c1][1] = x; coda[c1][2] = y; c1 = n; }
static void ingressi(void) {
    for (int i = 0; i < 16 && nev < MAX; i++) {
        char n[32]; sprintf(n, "/dev/input/event%d", i); int f = open(n, O_RDONLY | O_NONBLOCK | O_CLOEXEC);
        if (f < 0) continue;
        struct input_absinfo a;
        if (!ioctl(f, EVIOCGABS(ABS_X), &a) && a.maximum > 0) { minx = a.minimum; maxx = a.maximum; if (!ioctl(f, EVIOCGABS(ABS_Y), &a)) { miny = a.minimum; maxy = a.maximum; } }
        ev[nev++] = f;
    }
}
static int tasto(int k) {
    switch (k) {
        case KEY_UP: return -1; case KEY_DOWN: return -2; case KEY_LEFT: return -3; case KEY_RIGHT: return -4; case KEY_ENTER: return -5;
        case KEY_ESC: case KEY_BACK: case KEY_F3: return -11; case KEY_F2: case KEY_PHONE: return -10;
        case KEY_MENU: case KEY_COMPOSE: case KEY_F8: case KEY_HOME: return 1001; case KEY_POWER: case KEY_F4: return 1002;
        case KEY_VOLUMEUP: case KEY_F11: return 1003; case KEY_VOLUMEDOWN: case KEY_F12: return 1004;
    }
    return 0;
}
int32_t nf_evento(void *q) {
    struct input_event e;
    if (c0 == c1) for (int i = 0; i < nev; i++) while ((c1 + 4) % 64 != c0 && read(ev[i], &e, sizeof e) == sizeof e) {
        if (e.type == EV_ABS && e.code == ABS_X && maxx > minx) { px = (int64_t)(e.value - minx) * LW / (maxx - minx + 1); mosso = 1; }
        else if (e.type == EV_ABS && e.code == ABS_Y && maxy > miny) { py = (int64_t)(e.value - miny) * LH / (maxy - miny + 1); mosso = 1; }
        else if (e.type == EV_KEY && (e.code == BTN_TOUCH || e.code == BTN_LEFT)) giu = e.value;
        else if (e.type == EV_KEY && e.value < 2) { int k = tasto(e.code); if (k) metti(e.value ? 4 : 5, k, 0); }
        else if (e.type == EV_SYN) {
            if (giu && !era) metti(1, px, py); else if (!giu && era) metti(3, px, py); else if (giu && mosso) metti(2, px, py);
            era = giu; mosso = 0;
        }
    }
    if (c0 == c1) return 0;
    memcpy(q, coda[c0], 12); c0 = (c0 + 1) % 64; return 1;
}

/* ---- file */
int32_t nf_apri(void *n, int32_t m) { return open(n, (m == 0 ? O_RDONLY : m == 1 ? O_WRONLY | O_CREAT | O_TRUNC : m == 2 ? O_WRONLY | O_CREAT : O_WRONLY | O_CREAT | O_APPEND) | O_CLOEXEC, 0644); }
void nf_chiudi(int32_t f) { if ((fcntl(f, F_GETFL) & O_ACCMODE) != O_RDONLY) fsync(f); close(f); }
int32_t nf_leggi(int32_t f, void *b, int32_t n) { int r; do r = read(f, b, n); while (r < 0 && errno == EINTR); return r; }
int32_t nf_scrivi(int32_t f, void *b, int32_t n) { int r; do r = write(f, b, n); while (r < 0 && errno == EINTR); return r; }
void nf_salta(int32_t f, int32_t n) { lseek(f, n, SEEK_CUR); }
int32_t nf_misura(void *n) { struct stat s; return stat(n, &s) || S_ISDIR(s.st_mode) || s.st_size > 0x7fffffff ? -1 : (int32_t)s.st_size; }
/* /sd/. conta solo se la scheda e' montata davvero. */
int32_t nf_cartella(void *n) { struct stat s, r; if (stat(n, &s)) return -1; if (!strcmp(n, "/sd/.") && !stat("/", &r) && r.st_dev == s.st_dev) return -1; return S_ISDIR(s.st_mode); }
int32_t nf_crea(void *n) { return mkdir(n, 0755); }
int32_t nf_elimina(void *n) { return remove(n); }
int32_t nf_rinomina(void *a, void *b) { int r = rename(a, b); sync(); return r; }
int32_t nf_elenca(void *n, void *q, int32_t max) {
    DIR *d = opendir(n); struct dirent *e; char *b = q; int p = 0;
    if (!d) return -1;
    while ((e = readdir(d))) {
        int l = strlen(e->d_name); if (e->d_name[0] == '.') continue;
        if (p + l + 2 > max) { closedir(d); return -2; }
        memcpy(b + p, e->d_name, l); p += l; if (e->d_type == DT_DIR) b[p++] = '/'; b[p++] = 0;
    }
    closedir(d); return p;
}

/* ---- immagini */
static uint8_t *foto; static int fw, fh;
int32_t nf_immagine(void *b, int32_t n, void *m) {
    int x, y, c; free(foto); foto = 0;
    if (!stbi_info_from_memory(b, n, &x, &y, &c) || (int64_t)x * y > 6000000) return 0;
    if (!(foto = stbi_load_from_memory(b, n, &fw, &fh, &c, 4))) return 0;
    ((int32_t *)m)[0] = fw; ((int32_t *)m)[1] = fh; return 1;
}
void nf_copia(void *q) { uint32_t *p = q; uint8_t *f = foto; if (p && f) for (int i = fw * fh; i--; f += 4) *p++ = (uint32_t)f[3] << 24 | f[0] << 16 | f[1] << 8 | f[2]; free(foto); foto = 0; }

/* ---- suono: la scrittura non aspetta mai; se il buffer e' pieno la nota si accorcia. */
void nf_nota(int32_t nota, int32_t ms) {
    static int f = -2, hz = 48000; static double fase;
    if (f == -2) { f = open("/dev/dsp", O_WRONLY | O_NONBLOCK | O_CLOEXEC); int a = AFMT_S16_LE, c = 2; if (f >= 0) { ioctl(f, SNDCTL_DSP_SETFMT, &a); ioctl(f, SNDCTL_DSP_CHANNELS, &c); ioctl(f, SNDCTL_DSP_SPEED, &hz); } }
    if (f < 0) return;
    int n = (int64_t)hz * (ms > 1500 ? 1500 : ms) / 1000, i = 0; double p = 440 * pow(2, (nota - 69) / 12.0) / hz; int16_t b[1024];
    while (i < n) {
        int k = 0; for (; k < 512 && i < n; k++, i++) { fase += p; fase -= floor(fase); double v = i < 200 ? i / 200.0 : n - i < 400 ? (n - i) / 400.0 : 1; b[k * 2] = b[k * 2 + 1] = sin(fase * 2 * M_PI) * v * 12000; }
        if (write(f, b, k * 4) < k * 4) break;
    }
}

/* ---- GPS: frasi NMEA da una porta seriale */
/* La seriale va zittita all'accensione: finche' ha l'eco, rimanda al ricevitore tutto quello che riceve. */
static int seriale(void) {
    const char *p = getenv("gps"); struct termios t; int f = open(p ? p : "/dev/ttyAMA1", O_RDONLY | O_NONBLOCK | O_NOCTTY | O_CLOEXEC);
    if (f >= 0 && !tcgetattr(f, &t)) { cfmakeraw(&t); cfsetspeed(&t, B9600); t.c_cflag |= CLOCAL | CREAD; tcsetattr(f, TCSANOW, &t); }
    return f;
}
int32_t nf_gps(void *b, int32_t n) {
    static int f = -2;
    if (f == -2) f = seriale();
    if (f < 0) return -1;
    int r = read(f, b, n); return r < 0 ? 0 : r;
}

/* ---- luce, batteria, spegnimento */
static int numero(const char *n) { char b[32]; int f = open(n, O_RDONLY | O_CLOEXEC), r = -1; if (f >= 0) { int k = read(f, b, 31); if (k > 0) { b[k] = 0; r = atoi(b); } close(f); } return r; }
static int cerca(const char *base, const char *file, char *o, int max) { DIR *d = opendir(base); struct dirent *e; int ok = 0; while (d && !ok && (e = readdir(d))) if (e->d_name[0] != '.') { snprintf(o, max, "%s/%s/%s", base, e->d_name, file); ok = !access(o, F_OK); } if (d) closedir(d); return ok; }
void nf_luce(int32_t c) {
    char n[400], m[400]; if (cerca("/sys/class/backlight", "brightness", n, 400) && cerca("/sys/class/backlight", "max_brightness", m, 400)) { int f = open(n, O_WRONLY | O_CLOEXEC); if (f >= 0) { dprintf(f, "%d", numero(m) * c / 100); close(f); } }
    if (!c && fb) { memset(fb, 0, ff.line_length * LH); memset(prima, 0, LW * LH * 4); }
}
int32_t nf_batteria(void) { char n[400]; return cerca("/sys/class/power_supply", "capacity", n, 400) ? numero(n) : -1; }
void nf_spegni(int32_t r) { sync(); _exit(r ? 41 : 40); }

/* ---- guasti: dove si e' fermato, da leggere con addr2line su build/sistema/init-simboli */
extern char __executable_start, etext;
static void guasto(int n, siginfo_t *i, void *q) {
    mcontext_t *m = &((ucontext_t *)q)->uc_mcontext; uint32_t *p = (uint32_t *)m->arm_sp;
    dprintf(2, "[nightfalls] guasto %d a %p, pc %lx lr %lx, pila", n, i->si_addr, m->arm_pc, m->arm_lr);
    for (int k = 0, t = 0; k < 400 && t < 24; k++) if (p[k] > (uint32_t)&__executable_start && p[k] < (uint32_t)&etext && !(p[k] & 3)) { dprintf(2, " %x", p[k]); t++; }
    dprintf(2, "\n"); signal(n, SIG_DFL);
}
static void ascolta_guasti(void) {
    static char pila[16384]; stack_t s = {.ss_sp = pila, .ss_size = sizeof pila}; sigaltstack(&s, 0);
    struct sigaction a = {.sa_sigaction = guasto, .sa_flags = SA_SIGINFO | SA_ONSTACK | SA_RESETHAND};
    sigaction(SIGSEGV, &a, 0); sigaction(SIGBUS, &a, 0); sigaction(SIGILL, &a, 0); sigaction(SIGFPE, &a, 0); sigaction(SIGABRT, &a, 0);
}

/* ---- accensione */
static void monta(void) {
    mkdir("/proc", 0755); mkdir("/sys", 0755); mkdir("/dev", 0755); mkdir("/sd", 0755);
    mount("proc", "/proc", "proc", 0, 0); mount("sys", "/sys", "sysfs", 0, 0); mount("dev", "/dev", "devtmpfs", 0, 0);
    int f = open("/dev/console", O_RDWR); if (f >= 0) { dup2(f, 0); dup2(f, 1); dup2(f, 2); if (f > 2) close(f); }
}
static void scheda(void) {
    /* La scheda arriva un attimo dopo il nucleo. */
    const char *p[] = {"/dev/mmcblk0p1", "/dev/mmcblk0"}; int ok = 0;
    for (int i = 0; i < 40 && !ok; i++) { for (int j = 0; j < 2 && !ok; j++) ok = !mount(p[j], "/sd", "vfat", MS_NOATIME, "utf8,flush"); if (!ok) usleep(100000); }
    if (ok) { mkdir("/sd/Nightfalls", 0755); mkdir("/sd/Nightfalls/sistema", 0755); if (symlink("/sd/Nightfalls/sistema", "/memoria") && errno != EEXIST) nf_diario("la memoria non si apre"); }
    else { mkdir("/memoria", 0755); nf_diario("nessuna microSD: i dati si perdono allo spegnimento"); }
}
__attribute__((constructor)) static void accendi(void) {
    if (getpid() != 1) return;
    monta(); setenv("TZ", "CET-1CEST,M3.5.0,M10.5.0/3", 1); close(seriale()); schermo(); logo(); ingressi(); scheda();
    for (;;) {
        pid_t p = fork(); int s = 0; if (!p) { ascolta_guasti(); return; }
        while (p > 0 && waitpid(p, &s, 0) < 0 && errno == EINTR);
        sync();
        if (p > 0 && WIFEXITED(s) && (WEXITSTATUS(s) == 40 || WEXITSTATUS(s) == 41)) { if (fb) memset(fb, 0, ff.line_length * LH); nf_diario(umount("/sd") ? "la scheda era ancora in uso" : WEXITSTATUS(s) == 40 ? "spento" : "riavvio"); usleep(100000); reboot(WEXITSTATUS(s) == 40 ? RB_POWER_OFF : RB_AUTOBOOT); }
        dprintf(2, "[nightfalls] si e' fermato (stato %x): riparte\n", s); sleep(1);
    }
}

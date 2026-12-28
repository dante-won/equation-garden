// Spike: the Lean game server inside an iOS app bundle.
//
// The app has no screen. It starts the server on a second thread (see thread_host.c), replays one
// recorded session from the bundle and writes what the server answered to Documents/, where
// app-replay.py picks it up and compares it with the recording.
//
//   argv[1]  session file, relative to <bundle>/sessions (e.g. golden/recorded/01-rfl.jsonl)
//   argv[2]  content version (stands in for "<contentVersion>" in the recorded requests)
#include <libgen.h>
#include <mach/mach.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

int garden_main(int argc, char **argv);

static char *g_args[16];
static int g_nargs;

static void *lean_thread(void *unused) {
  (void)unused;
  garden_main(g_nargs, g_args);
  return NULL;
}

static double now_ms(void) {
  struct timespec t;
  clock_gettime(CLOCK_MONOTONIC, &t);
  return t.tv_sec * 1e3 + t.tv_nsec / 1e6;
}

static unsigned long long footprint(void) {
  task_vm_info_data_t info;
  mach_msg_type_number_t n = TASK_VM_INFO_COUNT;
  if (task_info(mach_task_self(), TASK_VM_INFO, (task_info_t)&info, &n) != KERN_SUCCESS) return 0;
  return info.phys_footprint;
}

// Writes `line` to `to` with every "<contentVersion>" replaced by `cv`.
static void send(FILE *to, const char *line, const char *cv) {
  static const char mark[] = "<contentVersion>";
  const char *p = line, *q;
  while ((q = strstr(p, mark))) {
    fwrite(p, 1, (size_t)(q - p), to);
    fputs(cv, to);
    p = q + sizeof mark - 1;
  }
  fputs(p, to);
  fflush(to);
}

int main(int argc, char **argv) {
  if (argc < 3) { fprintf(stderr, "usage: <session> <contentVersion>\n"); return 2; }
  char bundle[2048], path[4096], data[4096];
  strlcpy(bundle, argv[0], sizeof bundle);
  strlcpy(bundle, dirname(bundle), sizeof bundle);
  const char *home = getenv("HOME");

  snprintf(path, sizeof path, "%s/sessions/%s", bundle, argv[1]);
  FILE *session = fopen(path, "r");
  if (!session) { perror(path); return 2; }
  snprintf(path, sizeof path, "%s/Documents", home);
  mkdir(path, 0755);
  char flat[1024];
  strlcpy(flat, argv[1], sizeof flat);
  for (char *c = flat; *c; c++) if (*c == '/') *c = '_';
  snprintf(path, sizeof path, "%s/Documents/%s.out", home, flat);
  FILE *out = fopen(path, "w");
  if (!out) { perror(path); return 2; }

  int to_lean[2], from_lean[2];
  if (pipe(to_lean) || pipe(from_lean)) { perror("pipe"); return 2; }
  dup2(to_lean[0], 0);
  dup2(from_lean[1], 1);
  close(to_lean[0]);
  close(from_lean[1]);
  FILE *to = fdopen(to_lean[1], "w"), *from = fdopen(from_lean[0], "r");

  snprintf(data, sizeof data, "%s/gardendata", bundle);
  char *args[] = {"garden-server", "--root", data, "--ir", "sig", "--content-version", argv[2]};
  g_nargs = 7;
  memcpy(g_args, args, sizeof args);
  pthread_attr_t attr;
  pthread_attr_init(&attr);
  pthread_attr_setstacksize(&attr, (size_t)8 << 20);
  pthread_t lean;
  double t0 = now_ms();
  if (pthread_create(&lean, &attr, lean_thread, NULL)) { perror("pthread_create"); return 2; }

  char *line = NULL, *resp = NULL;
  size_t cap = 0, rcap = 0;
  if (getline(&resp, &rcap, from) <= 0) { fprintf(stderr, "no ready line\n"); return 3; }
  double ready = now_ms() - t0, total = 0, worst = 0;
  fputs(resp, out);
  int n = 0, row = 0;
  while (getline(&line, &cap, session) > 0) {
    if (row++ % 2 == 0) continue;            // row 0 is the ready line; even rows are recorded answers
    double t = now_ms();
    send(to, line, argv[2]);
    if (getline(&resp, &rcap, from) <= 0) { fprintf(stderr, "server stopped at request %d\n", n); return 3; }
    t = now_ms() - t;
    total += t;
    if (t > worst) worst = t;
    fputs(line, out);
    fputs(resp, out);
    n++;
  }
  fclose(out);
  fclose(to);                                  // end of input: the server loop ends
  pthread_join(lean, NULL);

  snprintf(path, sizeof path, "%s/Documents/%s.stats", home, flat);
  FILE *stats = fopen(path, "w");
  fprintf(stats, "{\"readyMs\":%.1f,\"exchanges\":%d,\"totalMs\":%.1f,\"maxMs\":%.1f,\"footprintBytes\":%llu}\n",
          ready, n, total, worst, footprint());
  fclose(stats);
  return 0;
}

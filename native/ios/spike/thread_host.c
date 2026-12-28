// Spike: runs the Lean game server the way an iOS app has to, inside the process on a second thread.
//
// An app cannot start a child process, so the server's `main` (renamed garden_main when Main.c is
// compiled) runs on a thread with its own stack, and its stdin/stdout are a pair of pipes.
// This host only pumps the real stdin/stdout through those pipes, so the PC tools
// (protocol/tools/record_golden.py) can replay sessions against it unchanged.
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>

int garden_main(int argc, char **argv);

static int g_argc;
static char **g_argv;
static int g_exit = 0;

static void *lean_thread(void *unused) {
  (void)unused;
  g_exit = garden_main(g_argc, g_argv);
  return NULL;
}

struct pump { int from, to; };

static void *pump_thread(void *p) {
  struct pump *q = p;
  char buf[1 << 16];
  ssize_t n;
  while ((n = read(q->from, buf, sizeof buf)) > 0) {
    ssize_t off = 0;
    while (off < n) {
      ssize_t w = write(q->to, buf + off, (size_t)(n - off));
      if (w <= 0) goto done;
      off += w;
    }
  }
done:
  close(q->to);
  return NULL;
}

int main(int argc, char **argv) {
  size_t stack_mb = 8;
  const char *s = getenv("GARDEN_STACK_MB");
  if (s) stack_mb = (size_t)atoi(s);

  int to_lean[2], from_lean[2];
  if (pipe(to_lean) || pipe(from_lean)) { perror("pipe"); return 2; }
  int real_in = dup(0), real_out = dup(1);
  dup2(to_lean[0], 0);
  dup2(from_lean[1], 1);
  close(to_lean[0]);
  close(from_lean[1]);

  g_argc = argc;
  g_argv = argv;
  pthread_attr_t attr;
  pthread_attr_init(&attr);
  pthread_attr_setstacksize(&attr, stack_mb << 20);
  pthread_t lean, in, out;
  struct pump pin = {real_in, to_lean[1]}, pout = {from_lean[0], real_out};
  pthread_create(&in, NULL, pump_thread, &pin);
  pthread_create(&out, NULL, pump_thread, &pout);
  if (pthread_create(&lean, &attr, lean_thread, NULL)) { perror("pthread_create"); return 2; }
  pthread_join(lean, NULL);
  fflush(stdout);
  close(1);            // the last write end of from_lean: lets the out pump finish
  pthread_join(out, NULL);
  return g_exit;
}

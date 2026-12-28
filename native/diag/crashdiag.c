// Debug helper: print fault address + backtrace (as offsets into this executable) to stderr.
#define _GNU_SOURCE
#include <signal.h>
#include <dlfcn.h>
#include <unistd.h>
#include <string.h>
#include <stdint.h>
#include <unwind.h>
#include <ucontext.h>

#include <malloc.h>
#include <stdlib.h>
static int g_mallopt_ret = -99;
static uintptr_t g_sample_before, g_sample_after;
static void wr(const char *s) { write(2, s, strlen(s)); }
static void wrhex(uintptr_t v) {
  char b[19]; b[0]='0'; b[1]='x'; for (int i=0;i<16;i++){ int d=(v>>(60-4*i))&15; b[2+i]= d<10?'0'+d:'a'+d-10;} b[18]=0; wr(b);
}
static void frame(uintptr_t pc) {
  Dl_info info;
  wr("  pc "); wrhex(pc);
  if (dladdr((void*)pc, &info) && info.dli_fbase) {
    wr(" "); wr(info.dli_fname ? strrchr(info.dli_fname,'/') ? strrchr(info.dli_fname,'/')+1 : info.dli_fname : "?");
    wr("+"); wrhex(pc - (uintptr_t)info.dli_fbase);
    if (info.dli_sname) { wr(" "); wr(info.dli_sname); }
  }
  wr("\n");
}
static int g_n;
static _Unwind_Reason_Code cb(struct _Unwind_Context *ctx, void *arg) {
  (void)arg; uintptr_t pc = _Unwind_GetIP(ctx); if (!pc || g_n++ > 40) return _URC_END_OF_STACK;
  frame(pc); return _URC_NO_REASON;
}
static void handler(int sig, siginfo_t *si, void *uc_) {
  ucontext_t *uc = (ucontext_t*)uc_;
  wr("\n*** CRASH signal "); wrhex(sig); wr(" addr "); wrhex((uintptr_t)si->si_addr); wr(" code "); wrhex(si->si_code); wr("\n");
  wr(" mallopt="); wrhex((uintptr_t)(intptr_t)g_mallopt_ret); wr(" ptr_before="); wrhex(g_sample_before); wr(" ptr_after="); wrhex(g_sample_after); wr("\n");
  wr(" fault "); frame(uc->uc_mcontext.pc);
  wr(" lr    "); frame(uc->uc_mcontext.regs[30]);
  wr(" backtrace:\n"); g_n = 0; _Unwind_Backtrace(cb, 0);
  // also walk frame pointers
  wr(" fp chain:\n");
  uintptr_t fp = uc->uc_mcontext.regs[29];
  for (int i = 0; i < 40 && fp && (fp & 7) == 0; i++) {
    uintptr_t *f = (uintptr_t*)fp; uintptr_t ret = f[1]; if (!ret) break; frame(ret); if (f[0] <= fp) break; fp = f[0];
  }
  signal(sig, SIG_DFL); raise(sig);
}
static int installing;
int __real_sigaction(int, const struct sigaction*, struct sigaction*);
int __wrap_sigaction(int sig, const struct sigaction *act, struct sigaction *old) {
  if (!installing && act && (sig == SIGSEGV || sig == SIGBUS)) { if (old) memset(old, 0, sizeof *old); return 0; }
  return __real_sigaction(sig, act, old);
}
static void install(void) {
  void *a = malloc(16); g_sample_before = (uintptr_t)a; free(a);
  g_mallopt_ret = mallopt(-204 /*M_BIONIC_SET_HEAP_TAGGING_LEVEL*/, 0 /*NONE*/);
  void *b = malloc(16); g_sample_after = (uintptr_t)b; free(b);
  static char altstack[65536];
  stack_t ss = { .ss_sp = altstack, .ss_size = sizeof altstack, .ss_flags = 0 }; sigaltstack(&ss, 0);
  struct sigaction sa; memset(&sa, 0, sizeof sa); sa.sa_sigaction = handler; sa.sa_flags = SA_SIGINFO | SA_ONSTACK;
  installing = 1; __real_sigaction(SIGSEGV, &sa, 0); __real_sigaction(SIGBUS, &sa, 0); __real_sigaction(SIGILL, &sa, 0); __real_sigaction(SIGABRT, &sa, 0); installing = 0;
}
__attribute__((section(".preinit_array"), used)) static void (*crashdiag_preinit)(void) = install;

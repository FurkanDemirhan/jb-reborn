/*
 * Copyright 2026 JB-Reborn Project
 *
 * Native wrapper for /system/bin/screenrecord: spawns app_process running
 * com.android.commands.screenrecord.ScreenRecord in its own process group,
 * catching SIGINT/SIGHUP/SIGTERM to request a clean MP4 finalization (moov flush)
 * over stdin pipe before exiting.
 */

#include <errno.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/wait.h>
#include <unistd.h>

static volatile sig_atomic_t gStop = 0;
static int gCtrlWriteFd = -1;

static void onSignal(int sig) {
    (void)sig;
    gStop = 1;
    if (gCtrlWriteFd >= 0) {
        const char ch = 'q';
        ssize_t unused = write(gCtrlWriteFd, &ch, 1);
        (void)unused;
        close(gCtrlWriteFd);
        gCtrlWriteFd = -1;
    }
    signal(SIGINT, SIG_DFL);
    signal(SIGHUP, SIG_DFL);
    signal(SIGTERM, SIG_DFL);
}

int main(int argc, char *argv[]) {
    int pfd[2];
    if (pipe(pfd) != 0) {
        perror("pipe");
        return 1;
    }

    pid_t pid = fork();
    if (pid < 0) {
        perror("fork");
        return 1;
    }

    if (pid == 0) {
        /* Run app_process in its own process group so Ctrl-C signals only the wrapper. */
        setpgid(0, 0);
        signal(SIGINT, SIG_IGN);
        signal(SIGHUP, SIG_IGN);
        close(pfd[1]);
        dup2(pfd[0], STDIN_FILENO);
        close(pfd[0]);

        setenv("CLASSPATH", "/system/framework/screenrecord.jar", 1);

        const int prefix = 3; /* app_process, /system/bin, ScreenRecord */
        char **cargv = (char **)calloc(argc + prefix + 1, sizeof(char *));
        if (!cargv) {
            _exit(1);
        }
        int i;
        cargv[0] = (char *)"/system/bin/app_process";
        cargv[1] = (char *)"/system/bin";
        cargv[2] = (char *)"com.android.commands.screenrecord.ScreenRecord";
        for (i = 1; i < argc; ++i) {
            cargv[prefix + i - 1] = argv[i];
        }
        cargv[prefix + argc - 1] = NULL;
        execv("/system/bin/app_process", cargv);
        perror("execv app_process");
        _exit(127);
    }

    close(pfd[0]);
    gCtrlWriteFd = pfd[1];

    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    sa.sa_handler = onSignal;
    sigemptyset(&sa.sa_mask);
    sigaction(SIGINT, &sa, NULL);
    sigaction(SIGHUP, &sa, NULL);
    sigaction(SIGTERM, &sa, NULL);

    int status = 0;
    while (waitpid(pid, &status, 0) < 0 && errno == EINTR) {
    }
    if (gCtrlWriteFd >= 0) {
        close(gCtrlWriteFd);
        gCtrlWriteFd = -1;
    }
    if (WIFEXITED(status)) {
        return WEXITSTATUS(status);
    }
    if (WIFSIGNALED(status)) {
        return 128 + WTERMSIG(status);
    }
    return 1;
}

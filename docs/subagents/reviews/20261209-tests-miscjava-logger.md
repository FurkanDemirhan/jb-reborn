# block-writer — ok

72 tests for java.util.logging.Logger: named/anonymous loggers, root and global logger, handlers, levels, filter, all log/logp/logrb forms, entering/exiting/throwing, Supplier overloads, parent and useParentHandlers propagation.

### questions
- Does the ROM's LogManager.checkAccess() pass for the shell user in app_process (no SecurityManager)? The setParent tests assume it does.

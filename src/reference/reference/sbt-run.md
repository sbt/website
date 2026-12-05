sbt run
=======

Synopsis
--------

`sbt` \[_query_ / \] `run` \[_args_\]<br>
`sbt` \[_query_ / \] `runMain` \[_args_\]<br>
`sbt` \[_query_ / \] `fgRun` \[_args_\]<br>
`sbt` \[_query_ / \] `fgRunMain` \[_args_\]

Description
-----------

The run family of tasks provide means for running the user program.

- The `run` task runs user program, by default on client-side
- The `runMain` task runs using the main class specified as the first argument, by default on client-side
- The `fgRun` task runs user program on server-side
- The `fgRunMain` task runs using the main class specified as the first argument, on server-side

### Client-side run

In sbt 1.x and earlier, `run` task ran the user program in the same Java virtual machine (JVM) as the sbt server. sbt 2.x implements _client-side run_: the `run` task creates a sandbox environment that contains the program, sends the information back to sbtn, and sbtn launches the user program in a fresh JVM.

There are several motivations for the client-side run.

1. **sys.exit support**. User code can call `sys.exit`, which normally shuts down the JVM.
In sbt 1.x, we needed to trap these `sys.exit` calls to prevent `run` from shutting down the sbt session, using the JDK SecurityManager; however, TrapExit was dropped in sbt 1.6.0 (2021) since JDK 17 deprecated SecurityManager feature. Because client-side run runs the user program in its own JVM, it can call `sys.exit`.
2. **Isolation**. User code can also start threads, or otherwise allocate resources that can be left running after the main method returns. Running user code in a separate JVM gives isolation between the sbt server and the user code.
3. **sbt server availability**. Since the program will run outside of the sbt server, it can become available to more requests by other clients, for example test or IDE integration.

### Using run from a task

Tooling and plugin authors can also use the run task to delegate the task functionality to an existing CLI program. This is a useful technique described in the [Isolate plugin classpath](../recipes/plugin-isolation.md) recipe.

Note that in sbt 2.x `run` and `runMain` return immediately with the `ClientJobParams` when `clientSide` is true, so the plugin should use `fgRun` or `fgRunMain` instead:

```scala
// BAD
somethingTask := Def.uncached {
  (Def.taskDyn {
    // does not work in sbt 2.x
    (foo / Compile / runMain).toTask(s" example.ExampleApp args")
  }).value
}

// GOOD
somethingTask := Def.uncached {
  (Def.taskDyn {
    (foo / Compile / fgRunMain).toTask(s" example.ExampleApp args")
  }).value
}
```

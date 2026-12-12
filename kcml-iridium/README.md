# KCML Iridium

A KCML extension module for the Iridium compiler testing framework.

Register extensions in the Iridium `pipeline` block with `kcmlFirExtension` or `kcmlIrExtension`.
FIR callbacks receive `frontend.fir` for creating declarations; IR callbacks receive a live `IrModule`
and can use `IrApi.factory` to inspect and change it. Iridium binds the factory to the active IR
callback, so tests do not need to install a provider themselves.

Iridium does not expose a parser or pre-FIR PSI hook, so this integration does not register KCML
syntax extensions.
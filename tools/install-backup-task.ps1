# Run locally after checking the repository and selecting a private backup directory.
[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory=$true)][string]$Destination,
    [ValidatePattern('^([01][0-9]|2[0-3]):[0-5][0-9]$')][string]$Time = '03:30',
    [string]$ServerRoot = (Join-Path $PSScriptRoot '..\Levincia-Server'),
    [switch]$IncludeDefinitions
)
$ErrorActionPreference = 'Stop'
$Python = (Get-Command python.exe -ErrorAction Stop).Source
$Script = (Resolve-Path (Join-Path $PSScriptRoot 'levincia_backup.py')).Path
$Server = (Resolve-Path $ServerRoot).Path
$Destination = [IO.Path]::GetFullPath($Destination)
$Repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if ($Destination.TrimEnd('\') -eq $Repo.TrimEnd('\') -or
    $Destination.StartsWith($Repo.TrimEnd('\') + '\', [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Backup location must be outside the repository.'
}
if ($Destination.Contains('"')) { throw 'Destination must not contain quotes.' }
$Arguments = '"{0}" create --server "{1}" --destination "{2}"' -f $Script,$Server,$Destination
if ($IncludeDefinitions) { $Arguments += ' --include-definitions' }
$Action = New-ScheduledTaskAction -Execute $Python -Argument $Arguments -WorkingDirectory $Repo
$Trigger = New-ScheduledTaskTrigger -Daily -At $Time
$Settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -MultipleInstances IgnoreNew -ExecutionTimeLimit (New-TimeSpan -Hours 2)
$Name = 'Levincia-Private-Backup'
if ($PSCmdlet.ShouldProcess($Name, "Register daily private backup at $Time")) {
    Register-ScheduledTask -TaskName $Name -Action $Action -Trigger $Trigger -Settings $Settings -Description 'Creates a local, verified Levincia snapshot. Runs as the current user.' -ErrorAction Stop
    Write-Host 'Scheduled. Run the task manually once and check LastTaskResult and the archive before relying on it.'
}

export interface Activity {
    id: number;
    name: string;
    description: string | null;
    deadline: string | null; // LocalDate es por ejemplo: "2026-10-31"
    isPredefined: boolean;
    status: 'ACTIVE' | 'COMPLETED';
    createdAt: string; // LocalDateTime es por ejemplo: "2026-09-26T14:38:00"
    createdByUserId: number;
}

export interface ActivityCreateDTO {
    name: string;
    description?: string;
    deadline?: string;
}
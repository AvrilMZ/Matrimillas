import {Activity} from "@/models/Activity.ts";
import {ActivityCreateDTO} from "@/models/Activity.ts";

const API_URL = "API_URL_DE_UN_ENV";

export const getActivities = async (groupId: number): Promise<Activity[]> => {
    const response = await fetch(`${API_URL}/groups/${groupId}/activities`);
    return response.json();
};

export const createActivity = async (groupId: number, dto: ActivityCreateDTO): Promise<Activity> => {
    const response = await fetch(`${API_URL}/groups/${groupId}/activities`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(dto)
    });
    return response.json();
};